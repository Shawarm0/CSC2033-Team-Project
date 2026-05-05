package com.team45.mysustainablecity.components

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
 * Instrumented UI tests for the reusable [BottomBar] component.
 *
 * Validates:
 * 1. The bottom bar successfully renders all required navigation tabs.
 * 2. Tapping a tab triggers the correct callback with the expected [Screen] destination.
 */
class BottomBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bottomBar_rendersAllNavigationTabs_successfully() {
        // Arrange: Render the bottom bar, defaulting to the Home screen
        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route,
                onScreenSelected = {}
            )
        }

        // Assert: Verify that all standard tabs exist and are visible on the screen.
        // The component capitalizes the route strings, so we check for the capitalized names.
        composeTestRule.onNodeWithText("Home").assertIsDisplayed()
        composeTestRule.onNodeWithText("Discover").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alerts").assertIsDisplayed()
    }

    @Test
    fun bottomBar_clickDiscoverTab_triggersCallbackWithCorrectScreen() {
        // Arrange
        var clickedScreen: Screen? = null

        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route, // Currently on Home
                onScreenSelected = { selected ->
                    clickedScreen = selected
                }
            )
        }

        // Act: Tap the Discover tab
        composeTestRule.onNodeWithText("Discover").performClick()

        // Assert: Verify the callback caught the exact Screen object we need to navigate to
        assertEquals(Screen.Discover, clickedScreen)
    }

    @Test
    fun bottomBar_clickAlertsTab_triggersCallbackWithCorrectScreen() {
        // Arrange
        var clickedScreen: Screen? = null

        composeTestRule.setContent {
            BottomBar(
                selectedScreen = Screen.Home.route, // Currently on Home
                onScreenSelected = { selected ->
                    clickedScreen = selected
                }
            )
        }

        // Act: Tap the Alerts tab
        composeTestRule.onNodeWithText("Alerts").performClick()

        // Assert: Verify the callback caught the exact Screen object we need to navigate to
        assertEquals(Screen.Alerts, clickedScreen)
    }
}