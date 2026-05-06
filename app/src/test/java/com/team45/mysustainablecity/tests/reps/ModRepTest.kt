package com.team45.mysustainablecity.tests.reps

import com.team45.mysustainablecity.reps.ModRep
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Unit tests for [ModRep].
 * This test suite validates the data fetching and mapping logic for the moderation repository.
 * It uses Ktor's MockEngine to intercept Supabase network calls and return fake JSON data,
 * ensuring tests run quickly and reliably without hitting a real database.
 */
class ModRepTest {

    // The system under test (SUT)
    private lateinit var modRep: ModRep

    /**
     * Verifies that [ModRep.loadModerationHistoryFromModUser] correctly fetches
     * and maps a list of moderation actions for a specific moderator.
     */
    @Test
    fun `loadModerationHistoryFromModUser returns a list of Moderation items`() = runTest {
        // Arrange: Define the test input and fake database response
        val testModId = "mod_123"
        val fakeJsonResponse = """
        [
          {
            "action_id": "1",
            "post_id": "post_1",
            "moderator_id": "$testModId",
            "action": "APPROVED",
            "reason": "Post follows all guidelines",
            "action_at": "2023-10-27T10:00:00Z"
          }
        ]
        """.trimIndent()

        // Arrange: Intercept the HTTP request and respond with our fake JSON
        val mockEngine = MockEngine {
            respond(
                content = fakeJsonResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        // Arrange: Build a dummy Supabase client using the mock network engine
        val fakeClient = createSupabaseClient(
            supabaseUrl = "https://dummy.supabase.co",
            supabaseKey = "dummy-key"
        ) {
            install(Postgrest)
            httpEngine = mockEngine
        }

        // Arrange: Initialize the repository with the mock client
        modRep = ModRep(client = fakeClient)

        // Act: Trigger the fetch operation
        modRep.loadModerationHistoryFromModUser(testModId)

        // Assert: Verify the repository correctly parsed the JSON into data classes
        val actualResult = modRep.moderationHistory.value
        assertEquals(1, actualResult.size)
        assertEquals("post_1", actualResult[0].postId)
        assertEquals("APPROVED", actualResult[0].action)
        assertEquals(testModId, actualResult[0].moderatorId)
    }

    /**
     * Verifies that [ModRep.getModerationHistoryFromPost] correctly fetches
     * and maps the moderation history for a specific post.
     */
    @Test
    fun `getModerationHistoryFromPost returns history for specific post`() = runTest {
        // Arrange: Define the test input and fake database response
        val testPostId = "post_123"
        val fakeJsonResponse = """
        [
          {
            "action_id": "2",
            "post_id": "$testPostId",
            "moderator_id": "mod_456",
            "action": "REJECTED",
            "reason": "Inappropriate content",
            "action_at": "2023-11-01T14:30:00Z"
          }
        ]
        """.trimIndent()

        // Arrange: Intercept the HTTP request and respond with our fake JSON
        val mockEngine = MockEngine {
            respond(
                content = fakeJsonResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        // Arrange: Build a dummy Supabase client using the mock network engine
        val fakeClient = createSupabaseClient(
            supabaseUrl = "https://dummy.supabase.co",
            supabaseKey = "dummy-key"
        ) {
            install(Postgrest)
            httpEngine = mockEngine
        }

        // Arrange: Initialize the repository with the mock client
        modRep = ModRep(client = fakeClient)

        // Act: Trigger the fetch operation for a specific post
        modRep.getModerationHistoryFromPost(testPostId)

        // Assert: Verify the data was mapped correctly and published to the flow
        val actualResult = modRep.moderationHistory.value
        assertEquals(1, actualResult.size)
        assertEquals(testPostId, actualResult[0].postId)
        assertEquals("mod_456", actualResult[0].moderatorId)
        assertEquals("REJECTED", actualResult[0].action)
    }
}