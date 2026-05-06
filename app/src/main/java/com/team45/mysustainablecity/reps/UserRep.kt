package com.team45.mysustainablecity.reps

import android.util.Log
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.data.classes.PostInfo
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.ChannelManager
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.collections.plus
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi

/**
 * Singleton repository for user authentication, profile management, and alerts.
 *
 * Wraps Supabase Auth operations (sign-up, login, logout, password/email updates)
 * and manages the current user's profile and alert notifications. Also handles
 * realtime alert subscriptions via [initialiseAlertsChannel].
 */
@OptIn(ExperimentalTime::class)
object UserRep {

    private val client get() = SupabaseClientProvider.client

    /** Exposes the Supabase auth session status for observation. */
    val sessionStatus get() = client.auth.sessionStatus

    private val _currentUser = MutableStateFlow<User?>(null)

    /** The currently authenticated user's profile, or null if not logged in. */
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    /** Observable list of alerts for the current user. */
    val alerts = MutableStateFlow(emptyList<Alert>())


    /**
     * Register user with Supabase Auth + insert profile
     */
    suspend fun registerUser(email: String, password: String) {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
    }

    /** Returns the cached current user, or null if not logged in. */
    fun getUser(): User? {
        return currentUser.value
    }

    /** Authenticates an existing user with email and password via Supabase Auth. */
    suspend fun loginUser(email: String, password: String) {
        val result = client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        Log.d("UserRep", "----- Sign in result: $result -----")
    }

    /** Signs the current user out of Supabase Auth. */
    suspend fun logout() {
        client.auth.signOut()
    }

    /**
     * Emits the current [User] profile whenever the auth session changes.
     *
     * Checks for an existing session on first collection, then continuously
     * observes session status updates from Supabase Auth.
     */
    @OptIn(ExperimentalUuidApi::class)
    fun observeSession(): Flow<User?> = flow {
        Log.d("UserRep", "Starting session observation")

        val existing = client.auth.currentSessionOrNull()

        if (existing != null) {
            Log.d("UserRep", "Existing session found")
            emit(loadUser(existing.user?.id))
        }

        client.auth.sessionStatus.collect { status ->
            Log.d("UserRep", "Session status update: $status")
            when (status) {
                is SessionStatus.Authenticated -> emit(loadUser(status.session.user?.id))
                is SessionStatus.NotAuthenticated -> emit(null)
                else -> Unit
            }
        }
    }.flowOn(Dispatchers.IO)

    /** Loads a user profile from the `users` table by their auth ID. */
    private suspend fun loadUser(id: String?): User? {
        if (id == null) {
            Log.e("UserRep", "Failed to load profile: User ID is null")
            return null
        }

        Log.d("UserRep", "Loading profile for $id")

        return client
            .from("users")
            .select {
                filter { eq("user_id", id) }
            }
            .decodeSingleOrNull<User>()
    }


    /**
     * Sets or updates the display username for the current user.
     *
     * @throws Exception with "Username already taken" if the unique constraint is violated.
     */
    suspend fun setUsername(username: String): Boolean {
        val userId = client.auth.currentUserOrNull()?.id ?: run {
            Log.e("UserRep", "setUsername: no authenticated user")
            return false
        }
        return try {
            client.from("users").update(mapOf("username" to username)) {
                filter { eq("user_id", userId) }
            }
            Log.d("UserRep", "Successfully set username for $userId")
            getSelf()
            true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to set username: ${e.message}")
            // Rethrow with a clean message so the ViewModel can surface it
            if (e.message?.contains("users_username_key") == true) {
                throw Exception("Username already taken")
            }
            throw e
        }
    }

    /**
     * Update a user in Supabase
     */
    suspend fun updateUser(user: User): Boolean {
        Log.d("UserRep", "Updating user profile for ${user.userID}")
        try {
            client.from("users").update(user) {
                filter {
                    eq("user_id", user.userID)
                }
            }
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to update user profile: ${e.message}")
            return false
        }
    }


    /** Deletes a user profile from the `users` table. */
    suspend fun deleteUser(id: String?): Boolean {
        if (id == null) {
            Log.e("UserRep", "Failed to delete user: User ID is null")
            return false
        }

        Log.d("UserRep", "Attempting to delete user profile for $id")
        try {
            client.from("users").delete {
                filter {
                    eq("user_id", id)
                }
            }
            Log.d("UserRep", "Successfully deleted user profile for $id")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to delete user profile: ${e.message}")
            return false
        }
    }

    /** Refreshes [currentUser] from the database for the currently authenticated session. */
    suspend fun getSelf(): User? {
        val currentUser = client.auth.currentUserOrNull()
        if (currentUser != null) {
            Log.d("UserRep", "Found currently authenticated user ${currentUser.id}, returning...")
            _currentUser.value = loadUser(currentUser.id)
            return _currentUser.value
        } else {
            Log.d("UserRep", "No user currently authenticated")
            _currentUser.value = null
            return _currentUser.value
        }
    }

    /** Updates the user's email in the `users` table (not Supabase Auth email). */
    suspend fun updateEmail(newEmail: String): Boolean {
        val userId = client.auth.currentUserOrNull()?.id ?: run {
            Log.e("UserRep", "updateEmail: no authenticated user")
            return false
        }
        return try {
            client.from("users").update(mapOf("email" to newEmail)) {
                filter { eq("user_id", userId) }
            }
            getSelf()
            Log.d("UserRep", "Successfully updated email for $userId")
            true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to update email: ${e.message}")
            throw e
        }
    }

    /**
     * Updates the user's password after verifying their current password.
     *
     * Re-authenticates first to confirm the current password, then applies the change.
     */
    suspend fun updatePassword(currentPassword: String, newPassword: String): Boolean {
        val email = client.auth.currentUserOrNull()?.email ?: run {
            Log.e("UserRep", "updatePassword: no authenticated user")
            return false
        }
        return try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = currentPassword
            }
            client.auth.updateUser { password = newPassword }
            true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to update password: ${e.message}")
            throw e
        }
    }

    /** Fetches all alerts for the given user and populates the [alerts] flow. */
    suspend fun getAlerts(userId: String?): StateFlow<List<Alert>> {
        //val alertsFlow = MutableStateFlow<List<Alert>>(emptyList())

        if (userId == null) return alerts

        try {
            alerts.value = client.from("alerts").select {
                filter { eq("user_id", userId) }
            }.decodeList<Alert>().reversed()
            Log.d("UserRep", "Alerts: $alerts")
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to get alerts: ${e.message}")
        }
        return alerts
    }

    /** Fetches a single alert by its ID. */
    suspend fun getSingleAlert(alertId: String?): Alert? {
        if (alertId == null) return null

        try {
            val alert = client.from("alerts").select {
                filter { eq("alert_id", alertId) }
            }.decodeSingleOrNull<Alert>()
            return alert
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to get alert: ${e.message}")
            return null
        }
    }

    /** Marks a single alert as read in the database. */
    suspend fun markAlertRead(alertId: String?): Boolean {
        if (alertId == null) {
            Log.e("UserRep", "Failed to mark alert as read: Alert ID is null")
            return false
        }

        try {
            client.from("alerts").update(mapOf("is_read" to true)) {    // Set is_read field to true, no need to check if it's false before
                filter { eq("alert_id", alertId) }
            }
            Log.d("UserRep", "Successfully marked alert: $alertId as read")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to mark alert as read: ${e.message}")
            return false
        }
    }

    /** Marks all of the current user's alerts as read. */
    suspend fun markAllRead(): Boolean {
        try {
            val userID = getSelf()?.userID

            if (userID == null) {
                Log.e("UserRep", "Failed to mark all alerts as read: User ID is null")
                return false
            }

            client.from("alerts").update(mapOf("is_read" to true)) {
                filter { eq("user_id", userID) }
            }
            Log.d("UserRep", "Successfully marked as read all alerts for user ${getSelf()?.userID}")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to mark all alerts as read: ${e.message}")
            return false
        }
    }

    /** Deletes a single alert by ID and removes it from the local [alerts] list. */
    suspend fun deleteAlert(alertId: String?): Boolean {
        if (alertId == null) {
            Log.e("UserRep", "Failed to delete alert: Alert ID is null")
            return false
        }

        try {
            client.from("alerts").delete {
                filter { eq("alert_id", alertId) }
            }
            alerts.value = alerts.value.filter { it.alertId != alertId }
            Log.d("UserRep", "Successfully deleted alert: $alertId")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to delete alert: ${e.message}")
            return false
        }
    }

    /** Deletes all alerts for the current user from the database. */
    suspend fun deleteAlerts(): Boolean {
        try {
            val userId = client.auth.currentUserOrNull()?.id

            if (userId == null) {
                Log.e("UserRep", "Failed to delete alerts: User ID is null")
                return false
            }
            client.from("alerts").delete {
                filter { eq("user_id", userId) }
            }
            Log.d("UserRep", "Successfully deleted alerts for user $userId")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to delete alerts: ${e.message}")
            return false
        }
    }

    /** Deletes all read alerts for the current user. */
    suspend fun clearAlerts(): Boolean {
        try {
            val userID = getSelf()?.userID

            if (userID == null) {
                Log.e("UserRep", "Failed to clear alerts: User ID is null")
                return false
            }

            client.from("alerts").delete {
                filter {
                    eq("user_id", userID)
                    eq("is_read", true)
                }
            }
            Log.d("UserRep", "Successfully clear alerts for user ${getSelf()?.userID}")
            return true
        } catch (e: Exception) {
            Log.e("UserRep", "Failed to clear alerts: ${e.message}")
            return false
        }
    }

    /**
     * Subscribes to the Supabase realtime channel for the `alerts` table.
     *
     * Handles INSERT and UPDATE events to keep [alerts] synchronised in real time.
     */
    suspend fun initialiseAlertsChannel() {
        getSelf() // Using this method to refresh the currentUser property
        val channel = ChannelManager.subscribeToAlertsChannel()

        channel.collect { action ->
            when (action) {
                is PostgresAction.Insert -> {

                    val alertId = action.record["alert_id"]?.toString()?.trim('"')
                    Log.d("UserRep", "New alert inserted: $alertId")

                    if (alertId != null) {
                        val newAlert = getSingleAlert(alertId)
                        Log.d("UserRep", "Is alert null?: ${newAlert == null}")
                        if (newAlert != null) {
                            //alerts.value += newAlert
                            alerts.value = listOf(newAlert) + alerts.value
                            Log.d("UserRep", "New alert added")
                        }
                    }
                }
                is PostgresAction.Update -> {
                    val alertId = action.record["alert_id"]?.toString()?.trim('"')
                    Log.d("UserRep", "Alert updated: $alertId")

                    if (alertId != null) {
                        val alert = getSingleAlert(alertId)
                        if (alert != null) {
                            alerts.value = alerts.value.map { if (it.alertId == alert.alertId) alert else it }  // If the alertId matches, replaced it with the updated one, otherwise replace it with itself (no change).
                            Log.d("UserRep", "Alert updated")
                        }
                    }
                }
                else -> Log.e("UserRep", "Unknown action: $action")
            }
        }
    }
}