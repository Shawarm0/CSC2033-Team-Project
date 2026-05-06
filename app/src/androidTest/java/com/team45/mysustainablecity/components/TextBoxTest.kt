package com.team45.mysustainablecity.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.team45.mysustainablecity.ui.components.CustomTextField
import com.team45.mysustainablecity.ui.components.PasswordTextField
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the reusable [CustomTextField] and [PasswordTextField] components.
 *
 * Validates:
 * 1. Text input updates correctly via hoisted state.
 * 2. Placeholder, label, and error messages render correctly.
 * 3. The 'floatsOnly' regex filter successfully blocks invalid characters.
 * 4. The clear button (X) successfully wipes the text field.
 */
class TextBoxTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // ---------------------------------------------------------------------------
    // CustomTextField Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that [CustomTextField] correctly renders both its label and placeholder text.
     */
    @Test
    fun customTextField_rendersPlaceholderAndLabel_successfully() {
        // Arrange
        val testLabel = "Email Address"
        val testPlaceholder = "Enter your email"

        composeTestRule.setContent {
            CustomTextField(
                value = "",
                onValueChange = {},
                label = testLabel,
                placeholder = testPlaceholder
            )
        }

        // Assert: Verify both the label and the placeholder are visible
        composeTestRule.onNodeWithText(testLabel).assertIsDisplayed()
        composeTestRule.onNodeWithText(testPlaceholder).assertIsDisplayed()
    }

    /**
     * Verifies that [CustomTextField] allows standard text input and correctly
     * updates its state.
     */
    @Test
    fun customTextField_allowsStandardTextInput() {
        // Arrange
        var textValue by mutableStateOf("")

        composeTestRule.setContent {
            CustomTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = "Name"
            )
        }

        // Act: Target the actual input field (not the label) and type
        val inputNode = composeTestRule.onNode(hasSetTextAction())
        inputNode.performTextInput("EcoChampion")

        // Assert: Verify the state was updated
        assertEquals("EcoChampion", textValue)
        inputNode.assertTextEquals("EcoChampion")
    }

    /**
     * Verifies that [CustomTextField] with the 'floatsOnly' filter correctly
     * blocks non-numeric characters and multiple decimal points.
     */
    @Test
    fun customTextField_floatsOnly_blocksLettersAndSymbols() {
        // Arrange
        var textValue by mutableStateOf("")

        composeTestRule.setContent {
            CustomTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = "Amount",
                floatsOnly = true // Enable the regex filter
            )
        }

        // Target the text field
        val inputNode = composeTestRule.onNode(hasSetTextAction())

        // Act & Assert 1: Type valid float
        inputNode.performTextInput("12.5")
        assertEquals("12.5", textValue)

        // Act & Assert 2: Try to type a letter (should be blocked by the filter)
        inputNode.performTextInput("a")
        assertEquals("12.5", textValue) // State remains unchanged

        // Act & Assert 3: Try to type a second decimal point (invalid float)
        inputNode.performTextInput(".")
        assertEquals("12.5", textValue) // State remains unchanged
    }

    /**
     * Verifies that the clear button in [CustomTextField] correctly wipes the
     * current text and triggers the `onClear` callback.
     */
    @Test
    fun customTextField_clearButton_wipesTextAndTriggersCallback() {
        // Arrange
        var textValue by mutableStateOf("Test Data")
        var clearCallbackTriggered = false

        composeTestRule.setContent {
            CustomTextField(
                value = textValue,
                onValueChange = { textValue = it },
                clearButton = true,
                onClear = { clearCallbackTriggered = true }
            )
        }

        // Act: Click the built-in "X" clear button
        composeTestRule.onNodeWithContentDescription("Clear Text").performClick()

        // Assert: Verify the text was wiped and the secondary callback fired
        assertEquals("", textValue)
        assert(clearCallbackTriggered) { "onClear callback was not fired" }
    }

    /**
     * Verifies that [CustomTextField] correctly renders an error message when
     * the `isError` flag is set to true.
     */
    @Test
    fun customTextField_errorState_rendersErrorMessage() {
        // Arrange
        val errorString = "This field is required!"

        composeTestRule.setContent {
            CustomTextField(
                value = "",
                onValueChange = {},
                isError = true,
                errorMessage = errorString
            )
        }

        // Assert: Verify the red error string appears on the screen
        composeTestRule.onNodeWithText(errorString).assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // PasswordTextField Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that [PasswordTextField] correctly captures and holds the text input.
     */
    @Test
    fun passwordTextField_acceptsTextValue() {
        // Arrange
        var passwordValue by mutableStateOf("")
        val secretPassword = "SuperSecretPassword123"

        composeTestRule.setContent {
            PasswordTextField(
                value = passwordValue,
                onValueChange = { passwordValue = it }
            )
        }

        // Act: Target the text field and enter the password
        val inputNode = composeTestRule.onNode(hasSetTextAction())
        inputNode.performTextInput(secretPassword)

        // Assert: Verify the hoisted state captured the typed password correctly.
        assertEquals(secretPassword, passwordValue)
    }
}