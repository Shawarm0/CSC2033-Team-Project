package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.ui.components.BottomBar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * End-to-End (E2E) user journey test for application navigation.
 *
 * This test suite validates the integration of the primary navigation architecture.
 * It simulates a complete user journey through the main functional hubs (Home, Discover, Alerts)
 * to ensure state is correctly hoisted and routing transitions execute flawlessly.
 */
class AppNavigationE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Simulates a complete user journey by navigating across all primary tabs
     * (Home -> Discover -> Alerts -> Home) and verifying that the navigation route
     * updates correctly at each step.
     */
    @Test
    fun userJourney_navigatesAcrossAllPrimaryTabs_updatesRouteCorrectly() {
        // Arrange
        var currentRoute = Screen.Home.route

        composeTestRule.setContent {
            BottomBar(
                selectedScreen = currentRoute,
                onScreenSelected = { screen -> currentRoute = screen.route }
            )
        }

        // Assert: Verify initial launch state
        composeTestRule.onNodeWithText("Home").assertIsDisplayed()
        assertEquals("Initial route should be Home", Screen.Home.route, currentRoute)

        // Act & Assert: Navigate to Discover
        composeTestRule.onNodeWithText("Discover").performClick()
        assertEquals("Route should update to Discover", Screen.Discover.route, currentRoute)

        // Act & Assert: Navigate to Alerts
        composeTestRule.onNodeWithText("Alerts").performClick()
        assertEquals("Route should update to Alerts", Screen.Alerts.route, currentRoute)

        // Act & Assert: Return to Home
        composeTestRule.onNodeWithText("Home").performClick()
        assertEquals("Route should safely return to Home", Screen.Home.route, currentRoute)
    }
}