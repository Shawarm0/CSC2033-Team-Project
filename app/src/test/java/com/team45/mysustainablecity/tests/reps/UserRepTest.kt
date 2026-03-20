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

@OptIn(ExperimentalCoroutinesApi::class)
class UserRepTest {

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

    @After
    fun tearDown() {
        // Reset coroutine dispatchers to avoid polluting other test classes
        Dispatchers.resetMain()

        // Remove the architecture executor delegate
        ArchTaskExecutor.getInstance().setDelegate(null)

        // Clear all MockK static and object mocks to ensure complete test isolation
        unmockkAll()
    }

    @Test
    fun `deleteUser returns false immediately when ID is null`() = runTest {
        // Arrange
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act
        val result = UserRep.deleteUser(null)

        // Assert
        assertFalse(result)
    }

    @Test
    fun `getAlerts returns a populated StateFlow when successful`() = runTest {
        // Arrange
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

        // Act
        val alertsFlow = UserRep.getAlerts("user-456")
        val alerts = alertsFlow.value

        // Assert
        assertEquals(1, alerts.size)
        assertEquals("test-alert-123", alerts[0].alertId)
    }

    @Test
    fun `markAlertRead returns true on successful database update`() = runTest {
        // Arrange
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        // Act
        val result = UserRep.markAlertRead("alert-123")

        // Assert
        assertTrue(result)
    }

    @Test
    fun `markAlertRead returns false when alertId is null`() = runTest {
        // Arrange
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act
        val result = UserRep.markAlertRead(null)

        // Assert
        assertFalse(result)
    }

    @Test
    fun `deleteAlert returns true on successful database delete`() = runTest {
        // Arrange
        val mockEngine = MockEngine { _ -> respond(content = "", status = HttpStatusCode.OK) }
        val mockSupabaseClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Postgrest)
            httpEngine = mockEngine
        }
        every { SupabaseClientProvider.client } returns mockSupabaseClient

        // Act
        val result = UserRep.deleteAlert("alert-123")

        // Assert
        assertTrue(result)
    }

    @Test
    fun `deleteAlert returns false when alertId is null`() = runTest {
        // Arrange
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {}
        every { SupabaseClientProvider.client } returns mockClient

        // Act
        val result = UserRep.deleteAlert(null)

        // Assert
        assertFalse(result)
    }

    @Test
    fun `updateUser returns true on successful database update`() = runTest {
        // Arrange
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

        // Act
        val result = UserRep.updateUser(fakeUser)

        // Assert
        assertTrue(result)
    }

    @Test
    fun `setUsername returns false when no user is authenticated`() = runTest {
        // Arrange
        // Provide a MockEngine returning 200 OK to silently consume background token refresh requests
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

        // Act
        val result = UserRep.setUsername("CoolUsername123")

        // Assert
        assertFalse(result)
    }

    @Test
    fun `clearAlerts returns false when user is not authenticated`() = runTest {
        // Arrange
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

        // Act
        val result = UserRep.clearAlerts()

        // Assert
        assertFalse(result)
    }

    @Test
    fun `markAllRead returns false when user is not authenticated`() = runTest {
        // Arrange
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

        // Act
        val result = UserRep.markAllRead()

        // Assert
        assertFalse(result)
    }
}