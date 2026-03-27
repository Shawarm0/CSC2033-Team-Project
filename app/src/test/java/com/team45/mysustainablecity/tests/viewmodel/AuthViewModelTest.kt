package com.team45.mysustainablecity.tests.viewmodel

import android.util.Log
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.mockk.*
import junit.framework.TestCase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AuthViewModelTest {

    private lateinit var authViewModel: AuthViewModel
    private lateinit var mockPostRep: PostRep

    // Unconfined dispatcher resolves race conditions between ViewModels and coroutine tests
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mock android.util.Log to prevent crash in JVM tests
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // 1. Mock the Singletons and Repositories
        // Since UserRep is an `object` in the main branch, we must use mockkObject
        mockkObject(UserRep)
        mockPostRep = mockk(relaxed = true)

        // 2. Mock Supabase Client (AuthViewModel init block requires it to check auth status)
        mockkObject(SupabaseClientProvider)
        val mockClient = createSupabaseClient("https://mock.supabase.co", "mock-key") {
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
            }
        }
        every { SupabaseClientProvider.client } returns mockClient

        // 3. Prevent the init{} block from hanging by providing a dummy flow
        every { UserRep.observeSession() } returns MutableStateFlow(null)

        // 4. Initialize ViewModel (Main branch expects PostRep, not UserRep!)
        authViewModel = AuthViewModel(postRep = mockPostRep)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `register success clears error`() = runTest {
        coEvery { UserRep.registerUser(any(), any()) } just Runs

        authViewModel.register("test@test.com", "password")

        assertNull(authViewModel.errorState.value)
    }

    @Test
    fun `register failure updates error state with mapped message`() = runTest {
        // We throw an exception the mapToUserMessage() function recognizes
        val exception = Exception("users_email_key")
        coEvery { UserRep.registerUser(any(), any()) } throws exception

        authViewModel.register("test@test.com", "password")

        // Assert against the user-friendly mapped message, not the raw exception
        assertEquals("Email already registered", authViewModel.errorState.value)
    }

    @Test
    fun `login success clears error`() = runTest {
        coEvery { UserRep.loginUser(any(), any()) } just Runs
        coEvery { UserRep.getSelf() } returns mockk(relaxed = true)

        authViewModel.login("test@test.com", "password")

        assertNull(authViewModel.errorState.value)
    }

    @Test
    fun `login failure updates error state with mapped message`() = runTest {
        val exception = Exception("invalid login credentials")
        coEvery { UserRep.loginUser(any(), any()) } throws exception

        authViewModel.login("test@test.com", "password")

        assertEquals("Incorrect email or password", authViewModel.errorState.value)
    }

    @Test
    fun `logout success updates isLoggedOut state`() = runTest {
        coEvery { UserRep.logout() } just Runs

        authViewModel.logout()

        assertTrue(authViewModel.isLoggedOut.value)
        assertNull(authViewModel.errorState.value)
    }

    @Test
    fun `logout failure updates error state`() = runTest {
        val exception = Exception("Network error")
        coEvery { UserRep.logout() } throws exception

        authViewModel.logout()

        assertEquals("Network error. Check your connection", authViewModel.errorState.value)
        assertFalse(authViewModel.isLoading.value)
    }

    @Test
    fun `observe session updates authState`() = runTest {
        val fakeUser = User(
            userID = "user123",
            email = "test@test.com",
            role = "user",
            createdAt = Instant.fromEpochMilliseconds(0),
            isActive = true
        )
        val sessionFlow = MutableStateFlow<User?>(fakeUser)
        every { UserRep.observeSession() } returns sessionFlow

        // Re-initialize ViewModel so its init{} block subscribes to our mocked fakeUser flow
        authViewModel = AuthViewModel(mockPostRep)

        assertEquals(fakeUser, authViewModel.authState.value)
    }
}