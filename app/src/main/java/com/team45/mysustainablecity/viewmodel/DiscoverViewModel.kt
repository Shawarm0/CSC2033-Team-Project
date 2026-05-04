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

class DiscoverViewModel(private val postRep: PostRep) : ViewModel() {

    val isModerator: StateFlow<Boolean> = UserRep.currentUser
        .map { it?.role == "mod" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _activeFilters = MutableStateFlow<Set<Tag>>(emptySet())
    val activeFilters: StateFlow<Set<Tag>> = _activeFilters.asStateFlow()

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

    suspend fun loadCommentsForPost(postId: String): CommentResponse? {
        return postRep.fetchCommentsForPost(postId)
    }


    /**
     * Returns the filtered list of [Post]s for the feed.
     * Call inside `derivedStateOf` in the composable so it only recomputes on filter changes.
     */
// In DiscoverViewModel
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

    val likedPosts: StateFlow<Map<String, Boolean>> = _likedPosts.asStateFlow()

    fun getLikeCount(post: Post): Int {
        return post.likes + (_likeAdjustments.value[post.id] ?: 0)
    }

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

    fun updateComment(commentId: String, content: String) {
        viewModelScope.launch {
            postRep.updateComment(commentId, content)
        }
    }

    val userPosts: StateFlow<List<Post>> = postRep.uiPosts
        .map { posts ->
            val userId = UserRep.currentUser.value?.userID ?: return@map emptyList()
            posts.filter { it.authorId == userId }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun createPost(title: String, body: String, imageUri: Uri?, position: LatLng?, context: Context, tags: Set<Tag>) {
        viewModelScope.launch {
            postRep.createPost(title, body, imageUri, position, context, tags)
        }
    }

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