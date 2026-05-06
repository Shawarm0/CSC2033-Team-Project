package com.team45.mysustainablecity.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.ChannelManager
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel managing authentication state and user profile operations.
 *
 * Observes the Supabase auth session and exposes reactive state for login,
 * registration, profile updates (username, email, password), and logout.
 * Also maps raw error messages to user-friendly strings.
 */
class AuthViewModel(
    private val postRep: PostRep,
) : ViewModel() {
    private val client = SupabaseClientProvider.client

    private val _authState = MutableStateFlow<User?>(null)
    val authState: StateFlow<User?> = _authState

    private val _isAuthenticated = MutableStateFlow(false)
    var isAuthenticated: StateFlow<Boolean> = _isAuthenticated

    private val _isSessionReady = MutableStateFlow(false)
    val isSessionReady: StateFlow<Boolean> = _isSessionReady

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _operationSuccess = MutableStateFlow<Boolean?>(null)
    val operationSuccess: StateFlow<Boolean?> = _operationSuccess

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState

    init {
        observeAuthState()
    }
    /**
     * Observe Supabase session automatically
     */
    private fun observeAuthState() {
        viewModelScope.launch {
            UserRep.observeSession().collect { user:User? ->
                _authState.value = user
                _isAuthenticated.value = client.auth.currentSessionOrNull()?.user?.id != null
                _isSessionReady.value = true

                if (user != null) {
                    Log.d("AuthViewModel", "----- Authenticated user: $user -----")
                } else {
                    Log.d("AuthViewModel", "----- User is null -----")
                }
            }
        }
    }



    fun register(
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null

            try {
                UserRep.registerUser(email, password)
                Log.d("AuthViewModel", "register requested\n\n")
            } catch (e: AuthRestException) {
                _errorState.value = mapToUserMessage(e.message)
            } catch (e: Exception) {
                _errorState.value = mapToUserMessage(e.message) ?: "User creation failed"
                Log.e("AuthViewModel", "----- Auth error: ${e.message} -----")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null

            try {
                UserRep.loginUser(email, password)
                UserRep.getSelf()
                Log.d("AuthViewModel", "----- Login request sent -----\n\n")
            } catch (e: AuthRestException) {
                Log.e("AuthViewModel", "----- Auth error: ${e.description} -----")
                _errorState.value = mapToUserMessage(e.message)
            } catch (e: Exception) {
                Log.e("AuthViewModel", "----- Login failed: ${e.message} -----\n\n")
                _errorState.value = mapToUserMessage(e.message)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Sets the error state with a user-friendly message. */
    fun errorState(message: String) {
        _errorState.value = mapToUserMessage(message)
    }
    /**
     * Update user profile
     */
    fun updateUser(user: User) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = UserRep.updateUser(user)
                if (result) {
                    _authState.value = user
                    Log.d("AuthViewModel", "successfully updated user")
                }
                _operationSuccess.value = result


            } catch (e: Exception) {
                Log.e("AuthViewModel", "Update user failed: ${e.message}")
                _operationSuccess.value = false
            }
            _isLoading.value = false
        }
    }

    fun getUser(): String? {
        return UserRep.getUser()?.username
    }

    /**
     * Delete user account
     */
    fun deleteUser(userId: String?) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val result = UserRep.deleteUser(userId)
                _operationSuccess.value = result

                if (result) {
                    _authState.value = null
                    _isAuthenticated.value = false
                    Log.d("AuthViewModel", "successfully deleted user")
                }

            } catch (e: Exception) {
                Log.e("AuthViewModel", "Delete user failed: ${e.message}")
                _operationSuccess.value = false
            }

            _isLoading.value = false
        }
    }

    fun clearOperationSuccess() {
        _operationSuccess.value = null
    }

    fun setUsername(username: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null
            try {
                val success = UserRep.setUsername(username)
                if (success) _authState.value = _authState.value?.copy(username = username)
                _operationSuccess.value = success
            } catch (e: Exception) {
                _errorState.value = mapToUserMessage(e.message) ?: "Failed to set username"
                _operationSuccess.value = false
            } finally {
                _isLoading.value = false
            }
        }
    }


    /**
     * Maps a raw backend error string to a user-friendly message.
     *
     * Recognises common Supabase/Auth error patterns such as duplicate
     * usernames, invalid credentials, and weak passwords.
     */
    fun mapToUserMessage(error: String?): String {
        if (error == null) return "Something went wrong"

        return when {
            error.contains("users_username_key") -> "Username already taken"
            error.contains("users_email_key") -> "Email already registered"
            error.contains("already been registered", ignoreCase = true) -> "Email already registered"
            error.contains("invalid login credentials", ignoreCase = true) -> "Incorrect password"
            error.contains("Password should be") -> "Password is too weak"
            error.contains("network", ignoreCase = true) -> "Network error. Check your connection"
            error.contains("row-level security", ignoreCase = true) -> "Permission denied. Please try again."

            else -> "Something went wrong. Please try again."
        }
    }

    /**
     * Load current user from database
     */
    fun loadSelf() {
        viewModelScope.launch {
            try {
                val user = UserRep.getSelf()
                _authState.value = user
                _isAuthenticated.value = user!= null
                Log.d("AuthViewModel", "successfully loaded self $user")

            } catch (e: Exception) {
                Log.e("AuthViewModel", "Failed to load user: ${e.message}")
            }
        }
    }

    private val _isLoggedOut = MutableStateFlow(false)
    val isLoggedOut: StateFlow<Boolean> = _isLoggedOut

    fun logout() {
        if (_isLoading.value) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null

            try {
                UserRep.logout()
                _isLoggedOut.value = true  // Signal immediately after logout call
            } catch (e: Exception) {
                _errorState.value = e.message ?: "Logout failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearLoggedOut() {
        _isLoggedOut.value = false
    }


    fun updateEmail(newEmail: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null
            try {
                val success = UserRep.updateEmail(newEmail)
                if (success) _authState.value = _authState.value?.copy(email = newEmail)
                _operationSuccess.value = success
            } catch (e: AuthRestException) {
                _errorState.value = mapToUserMessage(e.message)
                _operationSuccess.value = false
            } catch (e: Exception) {
                _errorState.value = mapToUserMessage(e.message)
                _operationSuccess.value = false
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updatePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null
            try {
                val success = UserRep.updatePassword(currentPassword, newPassword)
                _operationSuccess.value = success
            } catch (e: AuthRestException) {
                _errorState.value = mapToUserMessage(e.message)
                _operationSuccess.value = false
            } catch (e: Exception) {
                _errorState.value = mapToUserMessage(e.message)
                _operationSuccess.value = false
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorState.value = null
    }

}