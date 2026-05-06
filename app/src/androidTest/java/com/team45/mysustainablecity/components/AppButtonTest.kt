package com.team45.mysustainablecity.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.team45.mysustainablecity.ui.components.AppButton
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the reusable [AppButton] component.
 *
 * Validates:
 * 1. The button renders the correct text.
 * 2. The onClick callback is successfully triggered when enabled.
 * 3. The disabled state visually updates the button and strictly blocks click events.
 * 4. The button successfully renders when an optional icon (symbol) is provided.
 */
class AppButtonTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * Verifies that [AppButton] correctly renders the provided text and is
     * enabled by default.
     */
    @Test
    fun appButton_rendersText_successfully() {
        // Arrange
        val buttonText = "Save Changes"

        composeTestRule.setContent {
            AppButton(
                text = buttonText,
                onClick = {}
            )
        }

        // Assert: Verify the button appears on screen with the exact text and is enabled by default
        composeTestRule.onNodeWithText(buttonText)
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    /**
     * Verifies that clicking an enabled [AppButton] correctly triggers its `onClick` callback.
     */
    @Test
    fun appButton_click_triggersCallback() {
        // Arrange
        var wasClicked = false
        val buttonText = "Click Me"

        composeTestRule.setContent {
            AppButton(
                text = buttonText,
                onClick = { wasClicked = true }
            )
        }

        // Act: Perform a click on the button
        composeTestRule.onNodeWithText(buttonText).performClick()

        // Assert: Verify our boolean flipped to true
        assertTrue("The onClick callback was not triggered", wasClicked)
    }

    /**
     * Verifies that a disabled [AppButton] correctly prevents click events
     * and does not trigger its `onClick` callback.
     */
    @Test
    fun appButton_disabledState_preventsClick() {
        // Arrange
        var wasClicked = false
        val buttonText = "Disabled Button"

        composeTestRule.setContent {
            AppButton(
                text = buttonText,
                enabled = false,
                onClick = { wasClicked = true }
            )
        }

        // Assert 1: The button is recognized by Compose as disabled
        composeTestRule.onNodeWithText(buttonText).assertIsNotEnabled()

        // Act: Try to click it anyway
        composeTestRule.onNodeWithText(buttonText).performClick()

        // Assert 2: Verify the callback was strictly blocked
        assertFalse("Click bypassed the disabled state!", wasClicked)
    }

    /**
     * Verifies that [AppButton] correctly renders when an optional symbol (icon)
     * is provided alongside the text.
     */
    @Test
    fun appButton_withSymbol_rendersSuccessfully() {
        // Arrange
        val buttonText = "Confirm"

        composeTestRule.setContent {
            AppButton(
                text = buttonText,
                symbol = Icons.Default.CheckCircle,
                onClick = {}
            )
        }

        // Assert: Verify the button still renders properly when a symbol is injected
        composeTestRule.onNodeWithText(buttonText).assertIsDisplayed()
    }
}