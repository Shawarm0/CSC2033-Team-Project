package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.classes.Alert
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.ui.screens.AlertsScreen
import com.team45.mysustainablecity.viewmodel.AlertsViewModel
import io.mockk.*
import kotlinx.datetime.Clock
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/**
 * Instrumented UI tests for [AlertsScreen].
 *
 * This test suite validates the composition and rendering logic of the alerts view, ensuring:
 * 1. Static section headers for categorization correctly appear.
 * 2. Mocked alert data is properly filtered, parsed, and displayed based on timestamp categories.
 *
 * Note: Native instances of [AlertsViewModel] and the [UserRep] singleton are used to bypass
 * Dalvik VM limitations regarding StateFlow proxy generation on Android emulators.
 */
class AlertScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAlertsViewModel: AlertsViewModel

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        // Reset singleton state natively to avoid testing framework proxy crashes
        UserRep.alerts.value = emptyList()
        realAlertsViewModel = AlertsViewModel()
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
        // Arrange
        val recentAlert = mockk<Alert>(relaxed = true) {
            every { createdAt } returns Clock.System.now().minus(5.minutes)
        }
        val midAlert = mockk<Alert>(relaxed = true) {
            every { createdAt } returns Clock.System.now().minus(5.days)
        }

        // Inject data to ensure hourItems and thirtyDayItems are not empty
        UserRep.alerts.value = listOf(recentAlert, midAlert)

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp),
                alertsViewModel = realAlertsViewModel,
            )
        }

        // Assert
        // Notice the casing difference here!
        composeTestRule.onNodeWithText("Last Hour").assertIsDisplayed()
        composeTestRule.onNodeWithText("Last 30 Days").assertIsDisplayed()
    }

    @Test
    fun alertsScreen_rendersCategorizedAlerts() {
        // Arrange
        val recentAlert = mockk<Alert>(relaxed = true) {
            every { message } returns "EcoWarrior liked your post"
            every { createdAt } returns Clock.System.now().minus(5.minutes)
        }

        val olderAlert = mockk<Alert>(relaxed = true) {
            every { message } returns "CityCouncil resolved your issue"
            every { createdAt } returns Clock.System.now().minus(2.days)
        }

        // Act: Inject data natively into the repository
        UserRep.alerts.value = listOf(recentAlert, olderAlert)

        composeTestRule.setContent {
            AlertsScreen(
                navController = mockNavController,
                padding = PaddingValues(0.dp), // Changed from paddingValues
                alertsViewModel = realAlertsViewModel, // Changed from viewModel
            )
        }

        // Assert
        composeTestRule.onNodeWithText("EcoWarrior liked your post").assertIsDisplayed()
        composeTestRule.onNodeWithText("CityCouncil resolved your issue").assertIsDisplayed()
    }
}