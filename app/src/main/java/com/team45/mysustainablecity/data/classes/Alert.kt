package com.team45.mysustainablecity.data.classes

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.datetime.Instant

@Serializable
data class Alert(

    @SerialName("alert_id")
    val alertId: String? = null,

    @SerialName("user_id")
    val userId: String,

    val message: String,

    val type: String = "info",

    @SerialName("is_read")
    val isRead: Boolean = false,

    @SerialName("created_at")
    val createdAt: Instant? = null,

    @SerialName("post_id")
    val postId: String? = null,

    @SerialName("comment_id")
    val commentId: String? = null,


)

@Serializable
data class CategorisedAlerts(
    val lastHour: List<Alert> = emptyList(),
    val lastThirtyDays: List<Alert> = emptyList(),
    val older: List<Alert> = emptyList()
)

// This is how the screen wants it
@Serializable
data class AlertItem(
    val message: String,
    val timeAgo: String
)