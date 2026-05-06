package com.team45.mysustainablecity.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.data.classes.CommentDetail
import com.team45.mysustainablecity.data.classes.CommentResponse
import com.team45.mysustainablecity.data.classes.Location
import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.data.classes.PostTag
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import kotlinx.coroutines.flow.map
import com.team45.mysustainablecity.utils.Tag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * ViewModel for the Discover feed, post detail, and post management screens.
 *
 * Provides filtered post lists, like/comment operations, post creation/editing,
 * and moderation actions (approve, unapprove, reject). Also exposes the current
 * user's posts for the "My Posts" screen.
 */
class DiscoverViewModel(private val postRep: PostRep) : ViewModel() {

    /** Whether the current user has moderator privileges. */
    val isModerator: StateFlow<Boolean> = UserRep.currentUser
        .map { it?.role == "mod" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _activeFilters = MutableStateFlow<Set<Tag>>(emptySet())

    /** The currently active filter tags applied to the feed. */
    val activeFilters: StateFlow<Set<Tag>> = _activeFilters.asStateFlow()

    /**
     * Toggles the given [tag] in the active filter set.
     *
     * Status tags (APPROVED / AWAITING_APPROVAL) are mutually exclusive:
     * enabling one automatically removes the other.
     */
    fun toggleFilter(tag: Tag) {
        _activeFilters.value = if (tag in _activeFilters.value) {
            _activeFilters.value - tag
        } else {
            val otherStatus = when (tag) {
                Tag.APPROVED -> Tag.AWAITING_APPROVAL
                Tag.AWAITING_APPROVAL -> Tag.APPROVED
                else -> null
            }
            (_activeFilters.value - setOfNotNull(otherStatus)) + tag
        }
    }

    /** Fetches comments for the given [postId] from the repository. */
    suspend fun loadCommentsForPost(postId: String): CommentResponse? {
        return postRep.fetchCommentsForPost(postId)
    }


    /**
     * Filtered list of [Post]s for the feed.
     *
     * When no filters are active, all posts are returned. Otherwise only posts
     * matching every active filter tag are included.
     */
    val visiblePosts: StateFlow<List<Post>> = combine(
        postRep.uiPosts,
        _activeFilters
    ) { posts, filters ->
        if (filters.isEmpty()) posts
        else posts.filter { post -> filters.all { it in post.tags } }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )


    // Just tracks +1 or -1 adjustments made by the user
    private val _likeAdjustments = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _likedPosts = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** Map of post IDs to whether the current user has liked them. */
    val likedPosts: StateFlow<Map<String, Boolean>> = _likedPosts.asStateFlow()

    /**
     * Returns the adjusted like count for [post], incorporating any local optimistic changes.
     */
    fun getLikeCount(post: Post): Int {
        return post.likes + (_likeAdjustments.value[post.id] ?: 0)
    }

    /**
     * Returns a [StateFlow] that emits the [Post] matching [postId] with up-to-date like counts.
     *
     * Combines the canonical post list with local like adjustments so the detail
     * screen always reflects the latest state.
     */
    fun observePost(postId: String?): StateFlow<Post?> {
        return combine(postRep.uiPosts, _likeAdjustments) { posts, adjustments ->
            posts.find { it.id == postId }?.let { post ->
                post.copy(
                    likes = post.likes + (adjustments[post.id] ?: 0)
                )
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )
    }

    /**
     * Toggles the like state for [postId] optimistically and persists the change to the backend.
     */
    fun toggleLike(postId: String) {
        val currentlyLiked = _likedPosts.value[postId] == true
        val newLikedState = !currentlyLiked

        _likedPosts.value += (postId to newLikedState)
        val currentAdjustment = _likeAdjustments.value[postId] ?: 0
        _likeAdjustments.value += (postId to currentAdjustment + if (currentlyLiked) -1 else 1)

        viewModelScope.launch {
            postRep.toggleLike(postId, newLikedState)
        }
    }
    /**
     * Adds a comment optimistically (already reflected in the UI via local state in PostScreen)
     * and then persists it to the backend via [PostRep].
     */
    fun addComment(postId: String, content: String) {
        viewModelScope.launch {
            postRep.addComment(postId, content)
        }
    }

    /** Updates the text of an existing comment identified by [commentId]. */
    fun updateComment(commentId: String, content: String) {
        viewModelScope.launch {
            postRep.updateComment(commentId, content)
        }
    }

    /** Posts authored by the currently authenticated user, for the "My Posts" screen. */
    val userPosts: StateFlow<List<Post>> = postRep.uiPosts
        .map { posts ->
            val userId = UserRep.currentUser.value?.userID ?: return@map emptyList()
            posts.filter { it.authorId == userId }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Updates an existing post with new content.
     *
     * Applies the change optimistically to the local post list and skips the
     * next realtime update to avoid flicker, then persists via [PostRep].
     */
    fun updatePost(
        postId: String, title: String, body: String, position: LatLng?, tags: Set<Tag>,
        newImageUri: Uri? = null, removeImage: Boolean = false, context: Context? = null
    ) {
        val list = postRep.posts.value.toMutableList()
        val index = list.indexOfFirst { it.post.postId == postId }
        if (index != -1) {
            val existing = list[index]
            list[index] = existing.copy(
                post = existing.post.copy(
                    title = title,
                    content = body,
                    hasLocation = position != null
                ),
                tags = tags.filter { !it.isStatusTag }.map { PostTag(name = it.dbName) },
                location = position?.let { Location(latitude = it.latitude, longitude = it.longitude) },
                images = if (removeImage) emptyList() else existing.images
            )
            postRep.posts.value = list
        }

        postRep.skipNextRealtimeUpdate(postId)

        viewModelScope.launch {
            postRep.updatePost(postId, title, body, position, tags, newImageUri, removeImage, context)
        }
    }

    /** Creates a new post with the given content, optional image, location, and tags. */
    fun createPost(title: String, body: String, imageUri: Uri?, position: LatLng?, context: Context, tags: Set<Tag>) {
        viewModelScope.launch {
            postRep.createPost(title, body, imageUri, position, context, tags)
        }
    }

    /**
     * Approves a post (moderator action).
     *
     * Optimistically updates local state to "approved" and persists a
     * [Moderation] record via the repository.
     */
    fun approvePost(postId: String) {
        val list = postRep.posts.value.toMutableList()
        val index = list.indexOfFirst { it.post.postId == postId }
        if (index != -1) {
            val updated = list[index].copy(
                post = list[index].post.copy(status = "approved")
            )
            list[index] = updated
            postRep.posts.value = list
        }

        viewModelScope.launch {
            try {
                //UserRep.getSelf()
                val user = UserRep.currentUser.value
                if (user == null) {
                    throw Exception("Moderator not logged in")
                } else if (user.role != "mod") {
                    throw Exception("User is not a moderator")
                }

                val reason = "This is not a democracy"
                postRep.updatePostStatus(postId, "approved", Moderation(null, postId,
                    user.userID, "approve", reason,
                    Clock.System.now()))

                Log.d("DiscoverViewModel", "Post approved")

            } catch (e: Exception) {
                Log.e("DiscoverViewModel", "Approve failed: ${e.message}")
            }
        }
    }

    /**
     * Reverts a post to "awaiting approval" (moderator action).
     *
     * Optimistically updates local state and persists an "unapprove"
     * [Moderation] record via the repository.
     */
    fun unapprovePost(postId: String) {
        val list = postRep.posts.value.toMutableList()
        val index = list.indexOfFirst { it.post.postId == postId }
        if (index != -1) {
            val updated = list[index].copy(
                post = list[index].post.copy(status = "awaiting approval")
            )
            list[index] = updated
            postRep.posts.value = list
        }

        viewModelScope.launch {
            try {
                //UserRep.getSelf()
                val user = UserRep.currentUser.value
                if (user == null) {
                    throw Exception("Moderator not logged in")
                } else if (user.role != "mod") {
                    throw Exception("User is not a moderator")
                }

                val reason = "This is not a democracy"
                postRep.updatePostStatus(postId, "awaiting approval", Moderation(null, postId,
                    user.userID, "unapprove", reason,
                    Clock.System.now()))

                Log.d("DiscoverViewModel", "Post approved")
            } catch (e: Exception) {
                Log.e("DiscoverViewModel", "Approve failed: ${e.message}")
            }
        }
    }

    /**
     * Rejects a post (moderator action).
     *
     * Optimistically updates local state to "rejected" and persists a
     * [Moderation] record via the repository.
     */
    fun rejectPost(postId: String) {
        val list = postRep.posts.value.toMutableList()
        val index = list.indexOfFirst { it.post.postId == postId }
        if (index != -1) {
            val updated = list[index].copy(
                post = list[index].post.copy(status = "rejected")
            )
            list[index] = updated
            postRep.posts.value = list
        }

        viewModelScope.launch {

            try {
                //UserRep.getSelf() Should be unnecessary by this point
                val user = UserRep.currentUser.value
                if (user == null) {
                    throw Exception("Moderator not logged in")
                } else if (user.role != "mod") {
                    throw Exception("User is not a moderator")
                }

                val reason = "This is not a democracy"
                postRep.updatePostStatus(postId, "rejected", Moderation(null, postId,
                    user.userID, "reject", reason,
                    Clock.System.now()))

                Log.d("DiscoverViewModel", "Post rejected")

            } catch (e: Exception) {
                Log.e("DiscoverViewModel", "Reject failed: ${e.message}")
            }
        }
    }

}