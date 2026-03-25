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



class ModViewModel(
    private val modRep: ModRep,
    private val postRep: PostRep
) : ViewModel() {

    private val _moderationHistory = MutableStateFlow<List<Moderation>>(emptyList())
    val moderationHistory: StateFlow<List<Moderation>> = _moderationHistory

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error


    init {
        observeModerationHistory()
    }


    /**
     * Observe moderation history
     */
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


    /**
     * Approve post
     */
    fun approvePost(postId: String, moderation: Moderation) {
        viewModelScope.launch {

            try {

                postRep.updatePostStatus(postId, "approved", moderation)

                Log.d("ModViewModel", "Post approved")

            } catch (e: Exception) {

                Log.e("ModViewModel", "Approve failed: ${e.message}")
                _error.value = e.message
            }
        }
    }


    /**
     * Reject post
     */
    fun rejectPost(postId: String, moderation: Moderation) {
        viewModelScope.launch {

            try {

                postRep.updatePostStatus(postId, "rejected", moderation)

                Log.d("ModViewModel", "Post rejected")

            } catch (e: Exception) {

                Log.e("ModViewModel", "Reject failed: ${e.message}")
                _error.value = e.message
            }
        }
    }


    /**
     * Load moderation history for moderator
     */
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


    /**
     * Load moderation history for post
     */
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