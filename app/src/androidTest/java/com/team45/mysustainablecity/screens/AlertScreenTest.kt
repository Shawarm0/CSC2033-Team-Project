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

class AlertScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAlertsViewModel: AlertsViewModel

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        val mockEngine = MockEngine { request ->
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

    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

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