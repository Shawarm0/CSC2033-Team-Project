package com.team45.mysustainablecity.data.classes

import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.utils.Tag
import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Server-side models (deserialized from Supabase edge function responses)
// ---------------------------------------------------------------------------

/**
 * Full post payload returned by the `return_post_details2` edge function.
 *
 * Contains the core post data along with aggregated counts, tags, images,
 * optional location, and the author's username.
 */
@Serializable
data class PostInfo(
    val post: PostDetails,
    @SerialName("like_count") val likeCount: Int,
    @SerialName("comment_count") val commentCount: Int = 0,
    val tags: List<PostTag>,
    val images: List<Image>,
    val location: Location?,
    val username: Username
)

/**
 * Core post fields from the `posts` table.
 *
 * Provides derived date-only accessors for display purposes.
 */
@Serializable
data class PostDetails(
    @SerialName("post_id") val postId: String,
    @SerialName("author_id") val authorId: String,
    val title: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String?,
    @SerialName("updated_at") val updatedAt: String?,
    @SerialName("has_location") val hasLocation: Boolean,
    val status: String
) {
    /** Date portion of [createdAt] (everything before the 'T' separator). */
    val createdDate: String get() = createdAt.substringBefore("T")

    /** Date portion of [updatedAt], or null if never updated. */
    val updatedDate: String? get() = updatedAt?.substringBefore("T")

    /** Date portion of [expiresAt], or null if the post does not expire. */
    val expiresDate: String? get() = expiresAt?.substringBefore("T")
}

/** A row from the `tags` lookup table. */
@Serializable
data class TagRow(
    @SerialName("tag_id") val tagId: String,
    @SerialName("name") val name: String
)

/** A tag name nested within a [PostInfo] response. */
@Serializable
data class PostTag(
    val name: String
)

/** An image associated with a post, returned inside [PostInfo]. */
@Serializable
data class Image(
    val url: String,
    @SerialName("uploaded_at") val uploadedAt: Instant,
    val caption: String
)

/** Geographic coordinates for a post, from the `locations` table. */
@Serializable
data class Location(
    val latitude: Double,
    val longitude: Double
)

/** Wrapper for the author's display name in [PostInfo]. */
@Serializable
data class Username(
    val username: String
)

// ---------------------------------------------------------------------------
// UI-facing model
// ---------------------------------------------------------------------------

/**
 * Simplified post model consumed directly by Compose screens.
 *
 * Created from [PostInfo] via the [PostInfo.toPost] extension. Includes
 * pre-resolved tags, a single image URL, and an optional map position.
 */
data class Post(
    val id: String,
    val authorId: String = "",
    val username: String,
    val timeAgo: String,
    val title: String,
    val body: String,
    val likes: Int,
    val comments: Int,
    val tags: List<Tag> = emptyList(),
    val hasImage: Boolean = false,
    val imageUrl: String? = null,
    val position: LatLng? = null,
    val description: String = body,
) {
    /** Date portion of [timeAgo] for display. */
    val createdDate: String get() = timeAgo.substringBefore("T")
}

// ---------------------------------------------------------------------------
// Conversion
// ---------------------------------------------------------------------------

/**
 * Converts a server-side [PostInfo] into a UI-ready [Post].
 *
 * Maps tag names to [Tag] enum entries and derives a status tag from
 * the post's moderation status.
 */
fun PostInfo.toPost(): Post {
    val normalTags = tags.mapNotNull { postTag ->
        Tag.entries.find { it.dbName.equals(postTag.name, ignoreCase = true) }
    }

    val statusTag = when (post.status.lowercase()) {
        "temporary" -> Tag.TEMPORARY
        "awaiting approval" -> Tag.AWAITING_APPROVAL
        "approved" -> Tag.APPROVED
        else -> null
    }

    return Post(
        id = post.postId,
        authorId = post.authorId,
        username = username.username,
        timeAgo = post.createdDate,
        title = post.title,
        body = post.content,
        likes = likeCount,
        comments = commentCount,
        tags = if (statusTag != null) normalTags + statusTag else normalTags,
        hasImage = images.isNotEmpty(),
        imageUrl = images.firstOrNull()?.url,
        position = location?.let { LatLng(location.latitude, location.longitude) }
    )
}

// ---------------------------------------------------------------------------
// Comment models
// ---------------------------------------------------------------------------

/**
 * Response from the `get_post_engagement` edge function containing
 * all comments for a specific post.
 */
@Serializable
data class CommentResponse(
    @SerialName("post_id") val postId: String,
    @SerialName("comments_count") val commentsCount: Int,
    val comments: List<CommentDetail>
)

/**
 * A single comment with author info and engagement counts.
 */
@Serializable
data class CommentDetail(
    @SerialName("comment_id") val commentId: String,
    @SerialName("author_id") val authorId: String,
    val username: String?,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("comment_likes_count") val commentLikesCount: Int
)

// ---------------------------------------------------------------------------
// Insert DTOs (sent to Supabase when creating posts)
// ---------------------------------------------------------------------------

/** DTO for inserting a new row into the `posts` table. */
@Serializable
data class PostInsert(
    @SerialName("post_id") val postID: String,
    @SerialName("author_id") val authorID: String,
    val title: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    val status: String = "awaiting approval",
    val expires_at: String? = null,
    @SerialName("has_location") val hasLocation: Boolean = false,
)

/** DTO for inserting a new row into the `locations` table. */
@Serializable
data class LocationInsert(
    @SerialName("post_id") val postId: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
)

/** DTO for linking a post to a tag via the `post_tags` join table. */
@Serializable
data class PostTagInsert(
    @SerialName("post_id") val postId: String,
    @SerialName("tag_id") val tagId: String
)