package com.team45.mysustainablecity.data.classes

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a moderation action recorded in the `moderation_actions` table.
 *
 * Each entry captures a moderator's decision (approve, unapprove, or reject) on a post.
 *
 * @property actionId Primary key (server-generated).
 * @property postId Foreign key referencing the moderated post.
 * @property moderatorId Foreign key referencing the moderator who performed the action.
 * @property action The type of action taken (e.g. "approve", "unapprove", "reject").
 * @property reason The moderator's stated reason for the action.
 * @property actionAt Timestamp of when the action was performed.
 */
@Serializable
data class Moderation(
    @SerialName("action_id") val actionId: String? = null,
    @SerialName("post_id") val postId: String,
    @SerialName("moderator_id") val moderatorId: String,
    val action: String,
    val reason: String,
    @SerialName("action_at") val actionAt: Instant?
)