package com.team45.mysustainablecity.tests.reps

import android.os.Looper
import android.util.Log
import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.UserRep
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [UserRep].
 * This suite verifies user account actions and alert management. It employs deep
 * mocking to bypass Android-specific dependencies (like Looper and SharedPreferences)
 * and uses Ktor MockEngine to simulate database responses locally.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UserRepTest {

    /**
     * Prepares the test environment.
     * Overrides main thread checks, mutes Android logs, mocks the Android Looper,
     * and sets up the ability to inject custom Supabase clients into the Singleton provider.
     */
    @Before
    fun setup() {
        // Provide an unconfined dispatcher for synchronous coroutine execution in JVM tests
        Dispatchers.setMain(UnconfinedTestDispatcher())

        // Supabase Auth relies on Android's LifecycleObserver, which enforces main thread execution.
        // This delegate overrides ArchTaskExecutor to bypass the isMainThread() check during local unit tests.
        ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
            override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
            override fun postToMainThread(runnable: Runnable) = runnable.run()
            override fun isMainThread(): Boolean = true
        })

        // Mock Android logging to prevent UnsatisfiedLinkErrors when repositories log data
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Supabase Auth requires an Android Looper for background token refresh tasks.
        // Mocking the main looper prevents crashes in the JVM environment.
        mockkStatic(Looper::class)
        every { Looper.getMainLooper() } returns mockk(relaxed = true)

        // Hijack the singleton provider so we can inject mocked Supabase clients during tests
        mockkObject(SupabaseClientProvider)
    }

    /**
     * Cleans up the test environment.
     * Resets dispatchers, removes thread delegates, and clears all mocks to prevent test pollution.
     */
    @After
    fun tearDown() {
        // Reset coroutine dispatchers to avoid polluting other test classes
        Dispatchers.resetMain()

        // Remove the architecture executor delegate
        ArchTaskExecutor.getInstance().setDelegate(null)

        // Clear all MockK static and object mocks to ensure complete test isolation
        unmockkAll()
    }

    /**
     * Verifies that [UserRep.deleteUser] returns false early when the provided
     * user ID is null.
     */
    @Test
    fun `deleteUser returns false immediately when ID is null`() = runTest {
        // Arrange: Inject a dummy client
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to delete a user with a null ID
        val result = UserRep.deleteUser(null)

        // Assert: Should fail early and return false
        assertFalse(result)
    }

    /**
     * Verifies that [UserRep.getAlerts] correctly returns and maps alert data
     * into a StateFlow upon a successful repository fetch.
     */
    @Test
    fun `getAlerts returns a populated StateFlow when successful`() = runTest {
        // Arrange: Create fake JSON representing a user's alerts
        val fakeJsonResponse = """
            [
                {
                    "alert_id": "test-alert-123",
                    "user_id": "user-456",
                    "title": "Water Outage",
                    "message": "Water will be off at 2 PM",
                    "type": "outage",
                    "is_read": false,
                    "created_at": "2024-03-19T10:00:00Z"
                }
            ]
        """.trimIndent()

        val mockEngine = MockEngine { _ ->
            respond(
                content = fakeJsonResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        // Act: Fetch alerts for the user
        val alertsFlow = UserRep.getAlerts("user-456")
        val alerts = alertsFlow.value

        // Assert: Verify the flow is populated with correctly mapped data
        assertEquals(1, alerts.size)
        assertEquals("test-alert-123", alerts[0].alertId)
    }

    /**
     * Verifies that [UserRep.markAlertRead] returns true indicating success when
     * the database update for an alert is successful.
     */
    @Test
    fun `markAlertRead returns true on successful database update`() = runTest {
        // Arrange: Mock a successful (200 OK) response from the database
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        // Act: Attempt to mark an alert as read
        val result = UserRep.markAlertRead("alert-123")

        // Assert: The operation should report success
        assertTrue(result)
    }

    /**
     * Verifies that [UserRep.markAlertRead] fails gracefully and returns false
     * when provided with a null alert ID.
     */
    @Test
    fun `markAlertRead returns false when alertId is null`() = runTest {
        // Arrange: Inject a dummy client
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to update a null alert ID
        val result = UserRep.markAlertRead(null)

        // Assert: Should fail early
        assertFalse(result)
    }

    /**
     * Verifies that [UserRep.deleteAlert] returns true indicating success when
     * the database deletion of an alert is successful.
     */
    @Test
    fun `deleteAlert returns true on successful database delete`() = runTest {
        // Arrange: Mock a successful (200 OK) response from the database
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        // Act: Attempt to delete an alert
        val result = UserRep.deleteAlert("alert-123")

        // Assert: The operation should report success
        assertTrue(result)
    }

    /**
     * Verifies that [UserRep.deleteAlert] fails gracefully and returns false
     * when provided with a null alert ID.
     */
    @Test
    fun `deleteAlert returns false when alertId is null`() = runTest {
        // Arrange: Inject a dummy client
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to delete a null alert ID
        val result = UserRep.deleteAlert(null)

        // Assert: Should fail early
        assertFalse(result)
    }

    /**
     * Verifies that [UserRep.updateUser] returns true when the repository
     * successfully updates user profile data in the database.
     */
    @Test
    fun `updateUser returns true on successful database update`() = runTest {
        // Arrange: Mock a successful network response and build a mock User object
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        val fakeUser = User(
            userID = "user-123",
            email = "test@test.com",
            role = "user",
            createdAt = Instant.fromEpochMilliseconds(0),
            isActive = true,
            lastLoginAt = null
        )

        // Act: Attempt to update the user
        val result = UserRep.updateUser(fakeUser)

        // Assert: The operation should report success
        assertTrue(result)
    }

    /**
     * Verifies that [UserRep.setUsername] returns false when the operation is
     * attempted without an active, authenticated user session.
     */
    @Test
    fun `setUsername returns false when no user is authenticated`() = runTest {
        // Arrange: Provide a MockEngine returning 200 OK to silently consume background token refresh requests
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }

        // Provide relaxed mocks for session/cache to bypass Android storage requirements (SharedPreferences)
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
            }
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to set username while unauthenticated
        val result = UserRep.setUsername("CoolUsername123")

        // Assert: Should fail because session is invalid/null
        assertFalse(result)
    }

    /**
     * Verifies that [UserRep.clearAlerts] returns false when the operation is
     * attempted without an active, authenticated user session.
     */
    @Test
    fun `clearAlerts returns false when user is not authenticated`() = runTest {
        // Arrange: Setup auth mocks ensuring no active session
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
            }
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to clear all alerts
        val result = UserRep.clearAlerts()

        // Assert: Operation fails due to missing auth token
        assertFalse(result)
    }

    /**
     * Verifies that [UserRep.markAllRead] returns false when the operation is
     * attempted without an active, authenticated user session.
     */
    @Test
    fun `markAllRead returns false when user is not authenticated`() = runTest {
        // Arrange: Setup auth mocks ensuring no active session
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
            }
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockClient

        // Act: Attempt to mark all alerts read
        val result = UserRep.markAllRead()

        // Assert: Operation fails due to missing auth token
        assertFalse(result)
    }
}