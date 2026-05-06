package com.team45.mysustainablecity.tests.viewmodel

import android.util.Log
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.CodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.realtime.Realtime
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.*
import junit.framework.TestCase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.uuid.ExperimentalUuidApi

/**
 * Unit tests for [AuthViewModel].
 * * This test suite validates authentication workflows including registration, login,
 * and logout. It also ensures that repository exceptions are correctly caught and
 * mapped to user-friendly UI error messages.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AuthViewModelTest {

    // Swaps the Architecture Components background executor with a synchronous one for testing LiveData/StateFlow
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // The system under test (SUT)
    private lateinit var authViewModel: AuthViewModel

    // Mocked dependencies
    private lateinit var mockPostRep: PostRep

    // Test dispatcher that runs coroutines eagerly for simplified testing
    private val testDispatcher = UnconfinedTestDispatcher()

    /**
     * Prepares the test environment before each test runs.
     * Sets up a mocked Supabase client using Ktor MockEngine to prevent real network calls
     * and storage crashes in the local JVM environment.
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Log to prevent RuntimeExceptions
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Initialize a mock HTTP engine to simulate successful network responses for Supabase
        val mockEngine = MockEngine { _ ->
            respondOk()
        }

        // Build a testing Supabase client, disabling auto-storage behaviors that crash JVM tests
        val testClient = createSupabaseClient(
            supabaseUrl = "https://test.supabase.co",
            supabaseKey = "test-api-key"
        ) {
            httpEngine = mockEngine

            install(Auth) {
                sessionManager = mockk<SessionManager>(relaxed = true)
                codeVerifierCache = mockk<CodeVerifierCache>(relaxed = true)

                autoLoadFromStorage = false
                alwaysAutoRefresh = false
            }
            install(Realtime)
        }

        // Mock Singleton Providers to return our safely constructed test client
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns testClient

        // Mock Singleton Repositories
        mockkObject(UserRep)
        mockPostRep = mockk(relaxed = true)

        // Set default session state
        every { UserRep.observeSession() } returns MutableStateFlow(null)

        // Initialize the ViewModel
        authViewModel = AuthViewModel(postRep = mockPostRep)
    }

    /**
     * Cleans up the test environment after each test runs.
     * Resets coroutine dispatchers and clears all MockK mocks to prevent test pollution.
     */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    /**
     * Verifies that successful user registration clears any existing error state.
     */
    @Test
    fun `register success clears error`() = runTest {
        // Arrange: Mock successful registration
        coEvery { UserRep.registerUser(any(), any()) } just Runs

        // Act: Trigger registration
        authViewModel.register("test@test.com", "password")

        // Assert: Verify no errors are emitted
        assertNull(authViewModel.errorState.value)
    }

    /**
     * Verifies that a registration failure correctly updates the ViewModel's
     * error state with a mapped, user-friendly error message.
     */
    @Test
    fun `register failure updates error state with mapped message`() = runTest {
        // Arrange: Mock registration failure mimicking Supabase's duplicate email exception
        val exception = Exception("users_email_key")
        coEvery { UserRep.registerUser(any(), any()) } throws exception

        // Act: Trigger registration
        authViewModel.register("test@test.com", "password")

        // Assert: Verify the raw exception is mapped to a user-friendly string
        assertEquals("Email already registered", authViewModel.errorState.value)
    }

    /**
     * Verifies that a successful login clears any existing error state.
     */
    @Test
    fun `login success clears error`() = runTest {
        // Arrange: Mock successful login and profile retrieval
        coEvery { UserRep.loginUser(any(), any()) } just Runs
        coEvery { UserRep.getSelf() } returns mockk(relaxed = true)

        // Act: Trigger login
        authViewModel.login("test@test.com", "password")

        // Assert: Verify no errors are emitted
        assertNull(authViewModel.errorState.value)
    }

    /**
     * Verifies that a login failure correctly updates the ViewModel's error state
     * with a mapped, user-friendly message for incorrect credentials.
     */
    @Test
    fun `login failure updates error state with mapped message`() = runTest {
        // Arrange: Mock login failure mimicking Supabase's invalid credentials exception
        val exception = Exception("invalid login credentials")
        coEvery { UserRep.loginUser(any(), any()) } throws exception

        // Act: Trigger login
        authViewModel.login("test@test.com", "password")

        // Assert: Verify the raw exception is mapped to a user-friendly string
        assertEquals("Incorrect password", authViewModel.errorState.value)
    }

    /**
     * Verifies that a successful logout updates the ViewModel's internal state
     * to reflect the logged-out status.
     */
    @Test
    fun `logout success updates isLoggedOut state`() = runTest {
        // Arrange: Mock successful logout
        coEvery { UserRep.logout() } just Runs

        // Act: Trigger logout
        authViewModel.logout()

        // Assert: Verify navigation state is updated and no errors are present
        assertTrue(authViewModel.isLoggedOut.value)
        assertNull(authViewModel.errorState.value)
    }

    /**
     * Verifies that a network failure during logout correctly updates the
     * error state and handles the UI loading flag.
     */
    @Test
    fun `logout failure updates error state`() = runTest {
        // Arrange: Mock network failure during logout
        val exception = Exception("Network error")
        coEvery { UserRep.logout() } throws exception

        // Act: Trigger logout
        authViewModel.logout()

        // Assert: Verify error state is updated and loading is finished
        assertEquals("Network error", authViewModel.errorState.value)
        assertFalse(authViewModel.isLoading.value)
    }

    /**
     * Verifies that the ViewModel correctly observes and reflects changes in
     * the authentication session provided by the repository.
     */
    @Test
    fun `observe session updates authState`() = runTest {
        // Arrange: Create a fake active user session
        val fakeUser = User(
            userID = "user123",
            email = "test@test.com",
            role = "user",
            createdAt = Instant.fromEpochMilliseconds(0),
            isActive = true
        )
        val sessionFlow = MutableStateFlow<User?>(fakeUser)
        every { UserRep.observeSession() } returns sessionFlow

        // Act: Re-initialize ViewModel to trigger the init block session observer
        authViewModel = AuthViewModel(mockPostRep)

        // Assert: Verify the ViewModel successfully maps the repository session to its own state
        assertEquals(fakeUser, authViewModel.authState.value)
    }
}