package com.team45.mysustainablecity.reps

import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi

/**
 * Repository for querying the `moderation_actions` table.
 *
 * Provides methods to load moderation history filtered by moderator or by post.
 * Results are exposed via [moderationHistory] as a [StateFlow].
 */
@OptIn(ExperimentalUuidApi::class)
class ModRep(
    private val client: SupabaseClient = SupabaseClientProvider.client
) {

    private val _moderationHistory = MutableStateFlow<List<Moderation>>(emptyList())

    /** Observable list of moderation actions, updated by the load methods. */
    val moderationHistory: StateFlow<List<Moderation>> = _moderationHistory

    /**
     * Fetches all moderation actions performed by a specific moderator.
     *
     * @param modId The moderator's user ID.
     */
    suspend fun loadModerationHistoryFromModUser(modId: String) {
        val history = client
            .from("moderation_actions")
            .select { filter { eq("moderator_id", modId) } }
            .decodeList<Moderation>()

        _moderationHistory.value = history
    }

    /**
     * Fetches all moderation actions associated with a specific post.
     *
     * @param postId The post's unique ID.
     * @return The [moderationHistory] StateFlow, now populated with the query results.
     */
    suspend fun getModerationHistoryFromPost(postId: String): StateFlow<List<Moderation>> {
        val result = client
            .from("moderation_actions")
            .select { filter { eq("post_id", postId) } }
            .decodeList<Moderation>()

        _moderationHistory.value = result
        return moderationHistory
    }
}