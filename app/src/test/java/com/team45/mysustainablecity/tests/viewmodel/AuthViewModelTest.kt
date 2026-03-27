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

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AuthViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var authViewModel: AuthViewModel
    private lateinit var mockPostRep: PostRep
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        val mockEngine = MockEngine { request ->
            respondOk()
        }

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

        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns testClient

        mockkObject(UserRep)
        mockPostRep = mockk(relaxed = true)

        every { UserRep.observeSession() } returns MutableStateFlow(null)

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
        val exception = Exception("users_email_key")
        coEvery { UserRep.registerUser(any(), any()) } throws exception

        authViewModel.register("test@test.com", "password")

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

        assertEquals("Network error", authViewModel.errorState.value)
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

        authViewModel = AuthViewModel(mockPostRep)

        assertEquals(fakeUser, authViewModel.authState.value)
    }
}