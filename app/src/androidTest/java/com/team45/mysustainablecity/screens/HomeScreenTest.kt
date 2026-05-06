package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.ui.components.BottomBar
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the main application navigation wrapper.
 *
 * This test suite validates the composition and interactivity of the [BottomBar] component, ensuring:
 * 1. All primary navigation destinations (Home, Discover, Alerts) are rendered dynamically.
 * 2. User interactions correctly trigger the state-hoisted navigation callbacks with the correct route.
 * 3. The component safely handles interaction states without relying on external architecture (ViewModels).
 */
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that the [BottomBar] correctly renders all primary navigation items:
     * Home, Discover, and Alerts.
     */
    @Test
    fun bottomBar_rendersAllNavigationItems_successfully() {
        // Arrange
        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route,
                onScreenSelected = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("Home").assertIsDisplayed()
        composeTestRule.onNodeWithText("Discover").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alerts").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Interaction & Navigation Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that clicking the "Alerts" tab in the [BottomBar] correctly
     * triggers the navigation callback with the [Screen.Alerts] destination.
     */
    @Test
    fun bottomBar_clickingAlertsTab_triggersNavigationCallback() {
        // Arrange
        var emittedScreen: Screen? = null

        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route,
                onScreenSelected = { screen -> emittedScreen = screen }
            )
        }

        // Act
        composeTestRule.onNodeWithText("Alerts").performClick()

        // Assert
        assert(emittedScreen == Screen.Alerts) {
            "Expected callback to emit Screen.Alerts, but got $emittedScreen"
        }
    }

    /**
     * Verifies that clicking the "Discover" tab in the [BottomBar] correctly
     * triggers the navigation callback with the [Screen.Discover] destination.
     */
    @Test
    fun bottomBar_clickingDiscoverTab_triggersNavigationCallback() {
        // Arrange
        var emittedScreen: Screen? = null

        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route,
                onScreenSelected = { screen -> emittedScreen = screen }
            )
        }

        // Act
        composeTestRule.onNodeWithText("Discover").performClick()

        // Assert
        assert(emittedScreen == Screen.Discover) {
            "Expected callback to emit Screen.Discover, but got $emittedScreen"
        }
    }
}