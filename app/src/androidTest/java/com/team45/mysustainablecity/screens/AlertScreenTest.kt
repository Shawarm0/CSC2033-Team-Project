package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.ui.screens.AlertsScreen
import com.team45.mysustainablecity.viewmodel.AlertsViewModel
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.*
import kotlinx.datetime.Clock
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/**
 * Instrumented tests for the [AlertsScreen].
 *
 * This test suite verifies the UI behavior and state rendering of the Alerts screen.
 * It ensures that alerts are correctly categorized by time, displayed to the user,
 * and that interaction with UI elements (like "Clear all") triggers the appropriate
 * ViewModel actions.
 */
class AlertScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAlertsViewModel: AlertsViewModel

    /**
     * Initializes the test environment before each test case.
     * Mocks the [SupabaseClientProvider], sets up a mock HTTP engine,
     * and initializes the [AlertsViewModel] as a spy to track interactions.
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        val mockEngine = MockEngine { _ ->
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        mockkObject(SupabaseClientProvider)
        val dummyClient = createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = mockEngine
            install(Auth)
            install(Postgrest)
        }
        every { SupabaseClientProvider.client } returns dummyClient

        UserRep.alerts.value = emptyList()

        // ✨ THE FIX: Wrap the real ViewModel in a "Spy" so we can track its function calls
        realAlertsViewModel = spyk(AlertsViewModel())
    }

    /**
     * Cleans up all mocks and static mocks after each test case.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that the [AlertsScreen] correctly displays section headers
     * (e.g., "Last Hour", "Last 30 Days") based on the timestamps of the alerts.
     */
    @Test
    fun alertsScreen_rendersSectionHeaders() {
        val recentAlert = mockk<Alert>(relaxed = true) {
            every { createdAt } returns Clock.System.now().minus(5.minutes)
        }
        val midAlert = mockk<Alert>(relaxed = true) {
            every { createdAt } returns Clock.System.now().minus(5.days)
        }

        UserRep.alerts.value = listOf(recentAlert, midAlert)

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp),
                alertsViewModel = realAlertsViewModel,
            )
        }

        composeTestRule.onNodeWithText("Last Hour").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last 30 Days").assertIsDisplayed()
    }

    /**
     * Verifies that the [AlertsScreen] correctly renders alert messages
     * within their respective categories.
     */
    @Test
    fun alertsScreen_rendersCategorizedAlerts() {
        val recentAlert = mockk<Alert>(relaxed = true) {
            every { message } returns "EcoWarrior liked your post"
            every { createdAt } returns Clock.System.now().minus(5.minutes)
        }

        val olderAlert = mockk<Alert>(relaxed = true) {
            every { message } returns "CityCouncil resolved your issue"
            every { createdAt } returns Clock.System.now().minus(2.days)
        }

        UserRep.alerts.value = listOf(recentAlert, olderAlert)

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp),
                alertsViewModel = realAlertsViewModel,
            )
        }

        composeTestRule.onNodeWithText("EcoWarrior liked your post", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("CityCouncil resolved your issue", substring = true).assertIsDisplayed()
    }

    /**
     * Verifies that the [AlertsScreen] displays a placeholder message
     * when there are no alerts to show.
     */
    @Test
    fun alertsScreen_emptyState_showsNoAlertsMessage() {
        UserRep.alerts.value = emptyList()

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp),
                alertsViewModel = realAlertsViewModel,
            )
        }

        composeTestRule.onNodeWithText("No alerts yet").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // User Interaction Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that clicking the "Clear all" button on the [AlertsScreen]
     * correctly triggers the [AlertsViewModel.clearAll] method.
     */
    @Test
    fun alertsScreen_clickingClearAll_callsViewModel() {
        val recentAlert = mockk<Alert>(relaxed = true) {
            every { message } returns "System update available"
            every { createdAt } returns Clock.System.now().minus(5.minutes)
        }
        UserRep.alerts.value = listOf(recentAlert)

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp),
                alertsViewModel = realAlertsViewModel,
            )
        }

        composeTestRule.onNodeWithText("System update available", substring = true).assertIsDisplayed()

        // Act
        composeTestRule.onNodeWithText("Clear all").performClick()

        // Assert: Simply verify the UI button properly called the ViewModel
        verify(exactly = 1) { realAlertsViewModel.clearAll() }
    }

//    @Test
//    fun alertsScreen_clickingDismissX_callsViewModelWithCorrectId() {
//        val dismissibleAlert = mockk<Alert>(relaxed = true) {
//            every { alertId } returns "alert-123"
//            every { message } returns "Tap X to dismiss me"
//            every { createdAt } returns Clock.System.now().minus(5.minutes)
//        }
//        UserRep.alerts.value = listOf(dismissibleAlert)
//
//        composeTestRule.setContent {
//            AlertsScreen(
//                navController = mockNavController,
//                padding = PaddingValues(0.dp),
//                alertsViewModel = realAlertsViewModel,
//            )
//        }
//
//        composeTestRule.onNodeWithText("Tap X to dismiss me", substring = true).assertIsDisplayed()
//
//        // Act
//        composeTestRule.onNodeWithContentDescription("Dismiss alert").performClick()
//
//        // Assert: Verify the UI button passed the correct ID to the ViewModel
//        verify(exactly = 1) { realAlertsViewModel.markAlertAsRead("alert-123") }
//    }
}