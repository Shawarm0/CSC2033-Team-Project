package com.team45.mysustainablecity.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.data.classes.CategorisedAlerts
import com.team45.mysustainablecity.reps.UserRep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class AlertsViewModel (
    //private val userRep: UserRep,
): ViewModel(){
    private val _alerts = MutableStateFlow<List<Alert>>(emptyList())
    val alerts: StateFlow<List<Alert>> = _alerts
    private val _hourAlerts = MutableStateFlow<List<Alert>>(emptyList())
    val hourAlerts: StateFlow<List<Alert>> = _hourAlerts
    private val _thirtyDayAlerts = MutableStateFlow<List<Alert>>(emptyList())
    val thirtyDayAlerts: StateFlow<List<Alert>> = _thirtyDayAlerts
    private val _olderAlerts = MutableStateFlow<List<Alert>>(emptyList())
    val olderAlerts: StateFlow<List<Alert>> = _olderAlerts
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState

    /**
     * Load alerts for the user
     */
    fun loadAlerts() {
        viewModelScope.launch {

            _isLoading.value = true
            _errorState.value = null

            try {
                UserRep.getAlerts(UserRep.getSelf()?.userID).collect { alertsList ->
                    Log.d("AlertsViewModel", "Successfully loaded alerts: $alertsList")
                    _alerts.value = alertsList

                    // Categorise alerts
                    val alertsFlow = MutableStateFlow(CategorisedAlerts())

                    val now = Clock.System.now()
                    val hourAgo = now.minus(1.hours)
                    val thirtyDaysAgo = now.minus(30.days)

                    val categorised = CategorisedAlerts(
                        lastHour = _alerts.value.filter { it.createdAt!! >= hourAgo },
                        lastThirtyDays = _alerts.value.filter { it.createdAt!! >= thirtyDaysAgo && it.createdAt < hourAgo },
                        older = _alerts.value.filter { it.createdAt!! < thirtyDaysAgo }
                    )

                    alertsFlow.value = categorised

                    Log.d("AlertsViewModel", "Successfully categorised alerts: $categorised")
                    _hourAlerts.value = categorised.lastHour
                    Log.d("AlertsViewModel", "Hour alerts: ${hourAlerts.value}")
                    _thirtyDayAlerts.value = categorised.lastThirtyDays
                    Log.d("AlertsViewModel", "Thirty day alerts: ${thirtyDayAlerts.value}")
                    _olderAlerts.value = categorised.older
                    Log.d("AlertsViewModel", "Older alerts: ${olderAlerts.value}")
                    // Screen wants it in form of AlertItem???
                }



            } catch (e: Exception) {
                Log.e("AlertsViewModel", "Failed to load alerts: ${e.message}")
                _errorState.value = e.message

            } finally {
                _isLoading.value = false
            }
        }
    }


    /**
     * Mark alert as read
     */
    fun markAlertAsRead(alertId: String?) {
        viewModelScope.launch {

            _isLoading.value = true
            _errorState.value = null

            try {
                val success = UserRep.markAlertRead(alertId)

                if (success) {
                    Log.d("AlertsViewModel", "Alert marked as read")
                }else{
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