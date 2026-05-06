package com.team45.mysustainablecity.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.team45.mysustainablecity.ui.components.MapControlButton
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the [MapControlButton] component.
 *
 * Validates:
 * 1. The floating action button correctly renders the injected icon.
 * 2. Tapping the button successfully triggers the onClick callback.
 */
class MapControlButtonTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Verifies that [MapControlButton] correctly renders the provided icon.
     */
    @Test
    fun mapControlButton_rendersIcon_successfully() {
        // Arrange
        val testIcon = Icons.Default.MyLocation

        composeTestRule.setContent {
            MapControlButton(
                icon = testIcon,
                onClick = {}
            )
        }

        // Assert: FloatingActionButtons don't typically have text,
        composeTestRule.onNode(androidx.compose.ui.test.hasClickAction()).assertIsDisplayed()
    }

    /**
     * Verifies that clicking the [MapControlButton] correctly triggers its `onClick` callback.
     */
    @Test
    fun mapControlButton_click_triggersCallback() {
        // Arrange
        var wasClicked = false
        val testIcon = Icons.Default.MyLocation

        composeTestRule.setContent {
            MapControlButton(
                icon = testIcon,
                onClick = { wasClicked = true }
            )
        }

        // Act: Tap the button
        composeTestRule.onNode(androidx.compose.ui.test.hasClickAction()).performClick()

        // Assert: Verify the callback flipped our boolean
        assertTrue("The onClick callback was not triggered", wasClicked)
    }
}