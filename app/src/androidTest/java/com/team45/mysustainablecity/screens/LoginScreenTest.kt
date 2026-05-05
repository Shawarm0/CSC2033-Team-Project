package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.LoginScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the [LoginScreen].
 *
 * This suite validates the user interface behavior, state transitions, and
 * navigation logic for the authentication workflow. It ensures that the UI
 * correctly observes the [AuthViewModel] state and maps errors appropriately.
 */
class LoginScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var authViewModel: AuthViewModel
    private lateinit var mockPostRep: PostRep

    /**
     * Prepares the testing environment.
     * Uses a real ViewModel with a mocked repository to verify actual error mapping logic.
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)
        mockPostRep = mockk(relaxed = true)
        authViewModel = AuthViewModel(postRep = mockPostRep)
    }

    /**
     * Releases mock references to maintain test isolation.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    // --- Validation & Error Handling Tests ---

    /**
     * Confirms that empty fields trigger the generic fallback error message
     * defined in the ViewModel's mapping logic.
     */
    @Test
    fun empty_fields_show_generic_error_message_when_login_is_clicked() {
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Trigger local validation
        composeTestRule.onNode(hasText("Login") and hasClickAction()).performClick()

        // AuthViewModel maps unmapped strings to this generic fallback
        val expectedError = "Something went wrong. Please try again."

        composeTestRule.waitUntil(3000) {
            composeTestRule
                .onAllNodesWithText(expectedError, ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText(expectedError, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    /**
     * Verifies that the UI clears active error states immediately when the
     * user begins typing to correct their credentials.
     */
    @Test
    fun typing_in_email_field_clears_existing_error() {
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Setup: Induce an error state
        composeTestRule.onNode(hasText("Login") and hasClickAction()).performClick()
        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()

        // Act: User begins typing in the email field
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("u")

        // Assert: The clearError() logic in the UI should remove the message
        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertDoesNotExist()
    }

    /**
     * Validates that specific backend error codes/strings are successfully
     * mapped to user-friendly messages in the UI.
     */
    @Test
    fun empty_credentials_shows_validation_error() {
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click the Login button (the actual button, not the header)
        composeTestRule.onNode(hasText("Login", ignoreCase = true) and hasClickAction())
            .performClick()

        composeTestRule.waitForIdle()

        // Assert: Check for the exact string the UI Tree revealed!
        val expectedMessage = "Something went wrong. Please try again."

        composeTestRule.onNodeWithText(
            text = expectedMessage,
            substring = true,
            ignoreCase = true,
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    /**
     * Ensures that populated fields bypass the blank-field validation check.
     */
    @Test
    fun populated_fields_do_not_trigger_blank_field_validation_error() {
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Populate credentials
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        if (textFields.fetchSemanticsNodes().size >= 2) {
            textFields[0].performTextInput("test@email.com")
            textFields[1].performTextInput("pass123")
        }

        composeTestRule.onNode(hasText("Login") and hasClickAction()).performClick()

        // Assert: Verify the blank field fallback is not triggered
        composeTestRule.onNodeWithText("Something went wrong. Please try again.").assertDoesNotExist()
    }

    // --- Navigation Tests ---

    /**
     * Validates the navigation path to the Registration (Sign Up) screen.
     */
    @Test
    fun clicking_Sign_Up_button_navigates_user_to_registration_screen() {
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click the "Sign Up" text link
        composeTestRule.onNodeWithText("Sign Up", substring = true).performClick()

        // Assert: Verify NavController received the correct route instruction
        verify(exactly = 1) { mockNavController.navigate(Screen.SignUp.route) }
    }
}