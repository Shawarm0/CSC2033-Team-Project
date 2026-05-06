package com.team45.mysustainablecity.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.team45.mysustainablecity.ui.components.FilterPill
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the reusable [FilterPill] component.
 *
 * Validates:
 * 1. The pill renders the correct text label.
 * 2. The injected icon composable is successfully rendered.
 * 3. The onClick callback is successfully triggered when the pill is tapped.
 * 4. The pill safely renders in both selected and unselected states.
 */
class FilterPillTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Verifies that [FilterPill] correctly renders its text label and the provided icon.
     */
    @Test
    fun filterPill_rendersTextAndIcon_successfully() {
        // Arrange
        val pillText = "Green Space"
        val iconDescription = "Check Icon"

        composeTestRule.setContent {
            FilterPill(
                text = pillText,
                isSelected = false,
                onClick = {},
                icon = {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = iconDescription
                    )
                }
            )
        }

        // Assert: Verify both the text and the injected icon composable are displayed
        composeTestRule.onNodeWithText(pillText).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(iconDescription).assertIsDisplayed()
    }

    /**
     * Verifies that clicking the [FilterPill] correctly triggers its `onClick` callback.
     */
    @Test
    fun filterPill_click_triggersCallback() {
        // Arrange
        var wasClicked = false
        val pillText = "Electric Charger"

        composeTestRule.setContent {
            FilterPill(
                text = pillText,
                isSelected = false,
                onClick = { wasClicked = true },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Check Icon"
                    )
                }
            )
        }

        // Act: Tap the pill
        composeTestRule.onNodeWithText(pillText).performClick()

        // Assert: Verify the callback flipped our boolean
        assertTrue("The onClick callback was not triggered", wasClicked)
    }

    /**
     * Verifies that the [FilterPill] correctly renders in its selected state
     * without causing any layout or rendering issues.
     */
    @Test
    fun filterPill_selectedState_rendersWithoutCrashing() {
        // Arrange
        val pillText = "Selected Pill"

        composeTestRule.setContent {
            FilterPill(
                text = pillText,
                isSelected = true, // Forcing the selected state (triggers color/shadow changes)
                onClick = {},
                shadow = true,     // Testing the shadow elevation logic branch
                icon = {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Check Icon"
                    )
                }
            )
        }

        // Assert: Verify the text is displayed, confirming the selected styling didn't crash Compose
        composeTestRule.onNodeWithText(pillText).assertIsDisplayed()
    }
}