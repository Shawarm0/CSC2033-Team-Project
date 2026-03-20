package com.team45.mysustainablecity.tests.viewmodel

import android.os.Looper
import android.util.Log
import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [AuthViewModel].
 * * This suite verifies UI state transitions, error mapping, and interaction with the [UserRep] singleton.
 * It employs several architectural overrides to facilitate testing in a non-Android JVM environment.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var authViewModel: AuthViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        // Redirect the Main dispatcher to a test-controlled dispatcher to ensure coroutines run predictably.
        Dispatchers.setMain(testDispatcher)

        // Supabase and Lifecycle components utilize ArchTaskExecutor to enforce main-thread execution.
        // This delegate allows tests to bypass those checks.
        ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
            override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
            override fun postToMainThread(runnable: Runnable) = runnable.run()
            override fun isMainThread(): Boolean = true
        })

        // Mock the Android Looper, as the Supabase Auth plugin initializes background tasks requiring a message loop.
        mockkStatic(Looper::class)
        every { Looper.getMainLooper() } returns mockk(relaxed = true)

        // Mock static logging to prevent UnsatisfiedLinkErrors during ViewModel execution.
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Hijack singletons used by the ViewModel.
        mockkObject(UserRep)
        mockkObject(SupabaseClientProvider)

        // Provide a stubbed SupabaseClient to the Provider to prevent internal initialization crashes.
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
            }
        }
        every { SupabaseClientProvider.client } returns mockClient

        // Mock the repository's session flow used by the ViewModel's init block.
        every { UserRep.observeSession() } returns MutableStateFlow(null)

        authViewModel = AuthViewModel()
    }

    @After
    fun tearDown() {
        // Cleanup resources to maintain test isolation.
        Dispatchers.resetMain()
        ArchTaskExecutor.getInstance().setDelegate(null)
        unmockkAll()
    }

    @Test
    fun `login failure updates errorState with mapped user-friendly message`() = runTest {
        // Arrange: Mock the repository to throw a specific Supabase error.
        val errorMsg = "invalid login credentials"
        coEvery { UserRep.loginUser(any(), any()) } throws Exception(errorMsg)

        // Act
        authViewModel.login("test@test.com", "password")

        // Assert: Verify the ViewModel correctly mapped the internal error to a UI message.
        assertEquals("Incorrect email or password", authViewModel.errorState.value)
        assertFalse(authViewModel.isLoading.value)
    }

    @Test
    fun `register success clears existing error states`() = runTest {
        // Arrange: Pre-populate an error state.
        coEvery { UserRep.registerUser(any(), any()) } returns Unit
        authViewModel.errorState("Previous error")

        // Act
        authViewModel.register("new@test.com", "password123")

        // Assert: Verify state is reset upon a successful operation.
        assertNull(authViewModel.errorState.value)
        assertFalse(authViewModel.isLoading.value)
    }

    @Test
    fun `setUsername failure due to collision returns mapped error`() = runTest {
        // Arrange: Mock a database unique constraint violation.
        coEvery { UserRep.setUsername(any()) } throws Exception("users_username_key")

        // Act
        authViewModel.setUsername("existing_user")

        // Assert: Verify the collision error is mapped correctly.
        assertEquals("Username already taken", authViewModel.errorState.value)
        assertFalse(authViewModel.operationSuccess.value!!)
    }

    @Test
    fun `logout success updates isLoggedOut state flow`() = runTest {
        // Arrange
        coEvery { UserRep.logout() } returns Unit

        // Act
        authViewModel.logout()

        // Assert: Verify the navigation signal is sent.
        assertTrue(authViewModel.isLoggedOut.value)
    }

    @Test
    fun `authState and isSessionReady update when repository session emits a user`() = runTest {
        // Arrange: Create a reactive flow to simulate repository updates.
        val fakeUser = User(
            userID = "user-123",
            email = "test@test.com",
            role = "user",
            createdAt = Instant.fromEpochMilliseconds(0),
            isActive = true
        )
        val sessionFlow = MutableStateFlow<User?>(null)
        every { UserRep.observeSession() } returns sessionFlow

        // Re-initialize ViewModel to subscribe to the mocked flow.
        authViewModel = AuthViewModel()

        // Act: Emit the user into the flow.
        sessionFlow.value = fakeUser

        // Assert: Verify the ViewModel synchronized its state with the repository.
        assertEquals(fakeUser, authViewModel.authState.value)
        assertTrue(authViewModel.isSessionReady.value)
    }
}