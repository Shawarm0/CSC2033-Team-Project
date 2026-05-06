package com.team45.mysustainablecity.tests.viewmodel

import android.util.Log
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import app.cash.turbine.test
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.viewmodel.AlertsViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.*
import junit.framework.TestCase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlinx.datetime.Clock
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/**
 * Unit tests for [AlertsViewModel].
 * * This suite validates the business logic for managing user alerts, specifically ensuring:
 * 1. Alerts are correctly sorted into chronological categories (hour, 30-day, older).
 * 2. UI loading and error states accurately reflect background repository operations.
 * 3. The ViewModel correctly observes and reacts to Supabase authentication state changes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AlertsViewModelTest {

    // Swaps the Architecture Components background executor with a synchronous one for testing LiveData/StateFlow
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // The system under test (SUT)
    private lateinit var alertsViewModel: AlertsViewModel

    // Test dispatcher that runs coroutines eagerly for simplified, synchronous-style testing
    private val testDispatcher = UnconfinedTestDispatcher()

    // Fake StateFlows to simulate real-time data emissions from the UserRep singleton
    private val fakeSessionStatusFlow = MutableStateFlow<SessionStatus>(SessionStatus.NotAuthenticated(false))
    private val fakeAlertsFlow = MutableStateFlow<List<Alert>>(emptyList())

    /**
     * Prepares the isolated test environment before each test runs.
     * Intercepts Android-specific dependencies and the Supabase network client to prevent
     * local JVM crashes.
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Log to prevent UnsatisfiedLinkError crashes in the local JVM
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Mock a dummy Supabase client to prevent the Auth module from attempting to
        // access Android SharedPreferences (which do not exist in local unit tests).
        val mockEngine = MockEngine { respondOk() }
        val testClient = createSupabaseClient(
            supabaseUrl = "https://test.supabase.co",
            supabaseKey = "test-api-key"
        ) {
            httpEngine = mockEngine
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false // Critical: Disables SharedPreferences
                alwaysAutoRefresh = false
            }
        }
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns testClient

        // Hijack the UserRep singleton to fully control the data fed to the ViewModel
        mockkObject(UserRep)

        // Define default behaviors for properties accessed immediately during ViewModel initialization
        every { UserRep.sessionStatus } returns fakeSessionStatusFlow
        every { UserRep.alerts } returns fakeAlertsFlow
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
     * Verifies that the ViewModel automatically triggers alert loading and channel
     * initialization upon successful authentication.
     */
    @Test
    fun `init block triggers loadAlerts and initialiseAlertsChannel when session is authenticated`() = runTest {
        // Arrange: Mock the specific repository methods called inside the init block
        coEvery { UserRep.getAlerts(any()) } returns fakeAlertsFlow
        coEvery { UserRep.initialiseAlertsChannel() } just Runs
        val mockUser = mockk<User>(relaxed = true)
        coEvery { UserRep.getSelf() } returns mockUser

        // Act: Initialize the ViewModel and simulate an authenticated session emission
        alertsViewModel = AlertsViewModel()
        fakeSessionStatusFlow.value = SessionStatus.Authenticated(mockk<UserSession>(relaxed = true))

        // Assert: Verify that the ViewModel automatically triggered the data load and channel setup
        coVerify(exactly = 1) { UserRep.getAlerts(any()) }
        coVerify(exactly = 1) { UserRep.initialiseAlertsChannel() }
    }

    /**
     * Verifies that the alert sorting logic correctly categorizes alerts into
     * chronological groups based on their creation timestamps.
     */
    @Test
    fun `Alerts are correctly sorted into hour, thirtyDay, and older categories`() = runTest {
        // Arrange: Generate fake alerts positioned at specific points in time
        val now = Clock.System.now()
        val recentAlert = Alert(alertId = "1", userId = "u1", message = "Recent", createdAt = now.minus(30.minutes))
        val midAlert = Alert(alertId = "2", userId = "u1", message = "Mid", createdAt = now.minus(5.days))
        val oldAlert = Alert(alertId = "3", userId = "u1", message = "Old", createdAt = now.minus(40.days))

        // Push these alerts into the fake repository flow BEFORE initializing the ViewModel
        fakeAlertsFlow.value = listOf(recentAlert, midAlert, oldAlert)

        // Act: Initialize ViewModel (which executes the .map sorting logic on the flow)
        alertsViewModel = AlertsViewModel()

        // Assert: Use Turbine to verify each StateFlow correctly filtered the items.
        // Note: cancelAndIgnoreRemainingEvents() is required to prevent Turbine from deadlocking.
        alertsViewModel.hourAlertItems.test {
            val items = awaitItem()
            assertEquals(1, items.size)
            assertEquals("Recent", items[0].message)
            cancelAndIgnoreRemainingEvents()
        }

        alertsViewModel.thirtyDayAlertItems.test {
            val items = awaitItem()
            assertEquals(1, items.size)
            assertEquals("Mid", items[0].message)
            cancelAndIgnoreRemainingEvents()
        }

        alertsViewModel.olderAlertItems.test {
            val items = awaitItem()
            assertEquals(1, items.size)
            assertEquals("Old", items[0].message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Verifies that loading alerts correctly manages the UI loading and error states.
     */
    @Test
    fun `loadAlerts toggles loading state and clears error on success`() = runTest {
        // Arrange: Initialize ViewModel and mock a successful fetch with a slight delay.
        // The delay prevents StateFlow conflation, allowing Turbine to catch the 'true' emission.
        coEvery { UserRep.getAlerts(any()) } coAnswers {
            kotlinx.coroutines.delay(100)
            fakeAlertsFlow
        }
        alertsViewModel = AlertsViewModel()

        // Act & Assert: Monitor the loading state flow while manually triggering the fetch
        alertsViewModel.isLoading.test {
            assertEquals(false, awaitItem()) // Verify initial state

            alertsViewModel.loadAlerts() // Trigger action

            assertEquals(true, awaitItem())  // Verify state flips to true during delay
            assertEquals(false, awaitItem()) // Verify state flips back to false after completion
            cancelAndIgnoreRemainingEvents()
        }

        // Assert: Verify no errors occurred
        assertNull(alertsViewModel.errorState.value)
    }

    /**
     * Verifies that a failed alert load operation correctly updates the UI error state.
     */
    @Test
    fun `loadAlerts sets error state on exception`() = runTest {
        // Arrange: Initialize ViewModel and force a repository exception
        val errorMessage = "Network failure"
        coEvery { UserRep.getAlerts(any()) } throws Exception(errorMessage)
        alertsViewModel = AlertsViewModel()

        // Act: Trigger the load operation
        alertsViewModel.loadAlerts()

        // Assert: Verify the exception was caught and mapped to the UI error state
        assertEquals(errorMessage, alertsViewModel.errorState.value)
        assertFalse(alertsViewModel.isLoading.value) // Ensure loading is turned off
    }

//    @Test
//    fun `markAlertAsRead toggles loading state and returns success`() = runTest {
//        // Arrange: Initialize ViewModel and mock successful read marking with delay
//        val alertId = "alert123"
//        coEvery { UserRep.markAlertRead(alertId) } coAnswers {
//            kotlinx.coroutines.delay(100)
//            true
//        }
//        alertsViewModel = AlertsViewModel()
//
//        // Act & Assert: Monitor the loading state flow
//        alertsViewModel.isLoading.test {
//            assertEquals(false, awaitItem()) // Verify initial state
//
//            alertsViewModel.markAlertAsRead(alertId) // Trigger action
//
//            assertEquals(true, awaitItem())  // Verify loading starts
//            assertEquals(false, awaitItem()) // Verify loading finishes
//            cancelAndIgnoreRemainingEvents()
//        }
//
//        // Assert: Verify no error state was set
//        assertNull(alertsViewModel.errorState.value)
//    }
//
//    @Test
//    fun `markAlertAsRead sets error state when repository returns false`() = runTest {
//        // Arrange: Initialize ViewModel and simulate a generic repository failure
//        val alertId = "alert123"
//        coEvery { UserRep.markAlertRead(alertId) } returns false
//        alertsViewModel = AlertsViewModel()
//
//        // Act: Attempt to mark alert as read
//        alertsViewModel.markAlertAsRead(alertId)
//
//        // Assert: Verify the ViewModel handles the false return by setting a user-friendly error
//        assertEquals("Failed to mark alert as read", alertsViewModel.errorState.value)
//    }
}