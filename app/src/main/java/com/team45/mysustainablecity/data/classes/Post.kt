package com.team45.mysustainablecity.data.classes

import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.utils.Tag
import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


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
    val createdDate: String
        get() = createdAt.substringBefore("T")

    val updatedDate: String?
        get() = updatedAt?.substringBefore("T")

    val expiresDate: String?
        get() = expiresAt?.substringBefore("T")
}

@Serializable
data class TagRow(
    @SerialName("tag_id") val tagId: String,
    @SerialName("name")   val name: String
)

@Serializable
data class PostTagInsert(
    @SerialName("post_id") val postId: String,
    @SerialName("tag_id")  val tagId: String
)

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
    val createdDate: String
        get() = timeAgo.substringBefore("T")
}


@Serializable
data class PostTag (
    val name: String
)

@Serializable
data class Image (
    val url: String,
    @SerialName("uploaded_at") val uploadedAt: Instant,
    val caption: String
)

@Serializable
data class Location (
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class Username (
    val username: String
)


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
        timeAgo = post.createdDate, // 👈 use your helper here too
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

@Serializable
data class CommentResponse(
    @SerialName("post_id") val postId: String,
    @SerialName("comments_count") val commentsCount: Int,
    val comments: List<CommentDetail>
)

@Serializable
data class LocationInsert(
    @SerialName("post_id")   val postId: String,
    @SerialName("latitude")  val latitude: Double,
    @SerialName("longitude") val longitude: Double,
)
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

@Serializable
data class CommentDetail(
    @SerialName("comment_id") val commentId: String,
    @SerialName("author_id") val authorId: String,
    val username: String?,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("comment_likes_count") val commentLikesCount: Int
)