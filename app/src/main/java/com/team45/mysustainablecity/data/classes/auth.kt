package com.team45.mysustainablecity.data.classes

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi

/**
 * Represents a user profile from the Supabase `users` table.
 *
 * @property userID Unique user identifier (matches Supabase Auth UID).
 * @property email The user's email address.
 * @property role The user's role — either "user" or "mod".
 * @property username Display name chosen during sign-up.
 * @property createdAt Timestamp of account creation.
 * @property isActive Whether the account is currently active.
 * @property lastLoginAt Timestamp of the most recent login, if available.
 */
@Serializable
data class User @OptIn(ExperimentalUuidApi::class) constructor(
    @SerialName("user_id") val userID: String,
    val email: String,
    val role: String,
    val username: String? = "",
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("last_login_at") val lastLoginAt: Instant? = null
)
