package com.team45.mysustainablecity.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.data.classes.AlertItem
import com.team45.mysustainablecity.reps.UserRep
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * ViewModel for the Alerts screen.
 *
 * Partitions the user's alerts into three time-based buckets (last hour,
 * last 30 days, older) and converts them to UI-ready [AlertItem]s.
 * Automatically loads alerts and subscribes to realtime updates when
 * an authenticated session is detected.
 */
class AlertsViewModel : ViewModel() {

    /** Alerts received within the last hour. */
    val hourAlertItems: StateFlow<List<AlertItem>> = UserRep.alerts
        .map { list ->
            val hourAgo = Clock.System.now().minus(1.hours)
            list.filter { it.createdAt!! >= hourAgo }
                .map { parseAlertItem(it) }
        }.stateIn(viewModelScope,
            SharingStarted.WhileSubscribed(5000), emptyList())

    /** Alerts from the last 30 days, excluding the last hour. */
    val thirtyDayAlertItems: StateFlow<List<AlertItem>> = UserRep.alerts
        .map { list ->
            val hourAgo = Clock.System.now().minus(1.hours)
            val thirtyDaysAgo = Clock.System.now().minus(30.days)
            list.filter { it.createdAt!! >= thirtyDaysAgo && it.createdAt < hourAgo }
                .map { parseAlertItem(it) }
        }.stateIn(viewModelScope,
            SharingStarted.WhileSubscribed(5000), emptyList())


    /** Alerts older than 30 days. */
    val olderAlertItems: StateFlow<List<AlertItem>> = UserRep.alerts
        .map { list ->
            val thirtyDaysAgo = Clock.System.now().minus(30.days)
            list.filter { it.createdAt!! < thirtyDaysAgo }
                .map { parseAlertItem(it) }
        }.stateIn(viewModelScope,
            SharingStarted.WhileSubscribed(5000), emptyList())


    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState

    init {
        viewModelScope.launch {
            UserRep.sessionStatus.collect { status ->
                if (status is SessionStatus.Authenticated) {
                    try {
                        Log.d("AlertsViewModel", "Session detected, loading alerts...")
                        loadAlerts()
                        Log.d("AlertsViewModel", "Alerts loaded, initialising Realtime...")
                        UserRep.initialiseAlertsChannel()
                    } catch (e: Exception) {
                        Log.e("AlertsViewModel", "Error loading alerts", e)
                    }
                }
            }
        }
    }


    /**
     * Load alerts for the user
     */
    suspend fun loadAlerts() {
        _isLoading.value = true
        _errorState.value = null

        try {
            UserRep.getAlerts(UserRep.getSelf()?.userID)
            Log.d("AlertsViewModel", "Successfully loaded alerts: ${UserRep.alerts.value}")
        } catch (e: Exception) {
            Log.e("AlertsViewModel", "Failed to load alerts: ${e.message}")
            _errorState.value = e.message

        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Converts an [Alert] into an [AlertItem] with a human-readable relative timestamp.
     */
    private fun parseAlertItem(alert: Alert): AlertItem {
        // Message
        val message = alert.message

        // Time
        val createdAt = alert.createdAt
        val now = Clock.System.now()
        val duration = now - createdAt!!

        val timeAgo = when {
            duration < 1.minutes -> "Just now"
            duration < 1.hours -> "${duration.inWholeMinutes}m ago"
            duration < 24.hours -> "${duration.inWholeHours}h ago"
            duration < 30.days -> "${duration.inWholeDays}d ago"
            else -> "Over a month ago"
        }
        return AlertItem(alert.alertId, message, timeAgo)
    }


    /** Deletes a single alert by [alertId] and updates the loading/error state. */
    fun deleteAlert(alertId: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val success = UserRep.deleteAlert(alertId)

                if (success) {
                    Log.d("AlertsViewModel", "Alert $alertId deleted")
                } else {
                    _errorState.value = "Failed to delete alert $alertId"
                }
            } catch (e: Exception) {
                Log.e("AlertsViewModel", "Failed to delete alert: ${e.message}")
                _errorState.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Deletes all alerts for the current user regardless of read/unread status. */
    fun deleteAlerts() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val success = UserRep.deleteAlerts()

                if (success) {
                    Log.d("AlertsViewModel", "All alerts deleted")
                } else {
                    _errorState.value = "Failed to delete all alerts"
                }
            } catch (e: Exception) {
                Log.e("AlertsViewModel", "Failed to delete alerts: ${e.message}")
                _errorState.value = e.message
            }
        }
    }

    /** Clears all alerts by individually deleting each one from the backend. */
    fun clearAll() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // get all current alerts and mark them as read
                val allAlerts = UserRep.alerts.value
                allAlerts.forEach { alert ->
                    UserRep.deleteAlert(alert.alertId)
                }
                Log.d("AlertsViewModel", "All alerts cleared")
            } catch (e: Exception) {
                Log.e("AlertsViewModel", "Failed to clear alerts: ${e.message}")
                _errorState.value = e.message

            } finally {
                _isLoading.value = false
            }
        }
    }


    /** Marks a single alert as read in the backend by [alertId]. */
    fun markAlertAsRead(alertId: String?) {
        viewModelScope.launch {

            _isLoading.value = true
            _errorState.value = null

            try {
                val success = UserRep.markAlertRead(alertId)

                if (success) {
                    Log.d("AlertsViewModel", "Alert marked as read")
                } else {
                    _errorState.value = "Failed to mark alert as read"
                    Log.e("AlertsViewModel", "Failed to mark alert as read")
                }

            } catch (e: Exception) {
                Log.e("AlertsViewModel", "Failed to mark alert as read: ${e.message}")
                _errorState.value = e.message

            } finally {
                _isLoading.value = false
            }
        }
    }
}