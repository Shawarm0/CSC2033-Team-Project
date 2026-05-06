package com.team45.mysustainablecity.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.reps.ModRep
import com.team45.mysustainablecity.reps.PostRep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch


/**
 * ViewModel for moderation features.
 *
 * Exposes the moderation history and provides methods to load history
 * by moderator user or by post.
 */
class ModViewModel(
    private val postRep: PostRep,
    private val modRep: ModRep = ModRep()
) : ViewModel() {

    private val _moderationHistory = MutableStateFlow<List<Moderation>>(emptyList())

    /** The list of moderation actions, updated reactively from [ModRep]. */
    val moderationHistory: StateFlow<List<Moderation>> = _moderationHistory

    private val _isLoading = MutableStateFlow(false)

    /** Whether a moderation history load is in progress. */
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)

    /** The latest error message, or `null` if no error has occurred. */
    val error: StateFlow<String?> = _error

    init {
        observeModerationHistory()
    }


    /** Collects moderation history updates from [ModRep] and mirrors them to [_moderationHistory]. */
    private fun observeModerationHistory() {
        viewModelScope.launch {

            try {

                modRep.moderationHistory.collect { history ->

                    _moderationHistory.value = history

                    Log.d(
                        "ModViewModel",
                        "Moderation history updated: ${history.size}"
                    )
                }

            } catch (e: Exception) {

                Log.e("ModViewModel", "Error observing history: ${e.message}")
                _error.value = e.message
            }
        }
    }


//    /**
//     * Approve post
//     */
//    fun approvePost(postId: String) {
//        viewModelScope.launch {
//
//            try {
//                UserRep.getSelf()
//                val user = UserRep.currentUser.value
//                if (user == null) {
//                    throw Exception("Moderator not logged in")
//                } else if (user.role != "mod") {
//                    throw Exception("User is not a moderator")
//                }
//
//                postRep.updatePostStatus(postId, "approved", Moderation(null, postId,
//                    user.userID, "approve", "No offensive details",
//                    Clock.System.now()))
//
//                Log.d("ModViewModel", "Post approved")
//
//            } catch (e: Exception) {
//
//                Log.e("ModViewModel", "Approve failed: ${e.message}")
//                _error.value = e.message
//            }
//        }
//    }
//
//    /**
//     * Approve post
//     */
//    fun unapprovePost(postId: String, reason: String = "No reason given") {
//        viewModelScope.launch {
//
//            try {
//                UserRep.getSelf()
//                val user = UserRep.currentUser.value
//                if (user == null) {
//                    throw Exception("Moderator not logged in")
//                } else if (user.role != "mod") {
//                    throw Exception("User is not a moderator")
//                }
//
//                postRep.updatePostStatus(postId, "awaiting approval", Moderation(null, postId,
//                    user.userID, "unapprove", reason,
//                    Clock.System.now()))
//
//                Log.d("ModViewModel", "Post approved")
//
//            } catch (e: Exception) {
//
//                Log.e("ModViewModel", "Approve failed: ${e.message}")
//                _error.value = e.message
//            }
//        }
//    }
//
//    /**
//     * Reject post
//     */
//    fun rejectPost(postId: String, reason: String = "No reason given") {
//        viewModelScope.launch {
//
//            try {
//                UserRep.getSelf()
//                val user = UserRep.currentUser.value
//                if (user == null) {
//                    throw Exception("Moderator not logged in")
//                } else if (user.role != "mod") {
//                    throw Exception("User is not a moderator")
//                }
//
//                    postRep.updatePostStatus(postId, "rejected", Moderation(null, postId,
//                        user.userID, "reject", reason,
//                        Clock.System.now()))
//
//                Log.d("ModViewModel", "Post rejected")
//
//            } catch (e: Exception) {
//
//                Log.e("ModViewModel", "Reject failed: ${e.message}")
//                _error.value = e.message
//            }
//        }
//    }


    /** Loads the moderation history for a specific moderator identified by [modId]. */
    fun loadModerationHistoryFromModUser(modId: String) {
        viewModelScope.launch {

            _isLoading.value = true

            try {

                val mods = modRep.loadModerationHistoryFromModUser(modId)
                Log.d("ModViewModel", "loadedModHistoryByUserId:")


            } catch (e: Exception) {

                Log.e("ModViewModel", "Failed loading mod history: ${e.message}")
                _error.value = e.message

            } finally {

                _isLoading.value = false
            }
        }
    }


    /** Loads the moderation history for a specific post identified by [postId]. */
    fun loadModerationHistoryFromPost(postId: String) {
        viewModelScope.launch {

            _isLoading.value = true

            try {

                val mods = modRep.getModerationHistoryFromPost(postId)
                Log.d("ModViewModel", "loadedModHistoryByPostId:")


            } catch (e: Exception) {

                Log.e("ModViewModel", "Failed loading post history: ${e.message}")
                _error.value = e.message

            } finally {

                _isLoading.value = false
            }
        }
    }
}