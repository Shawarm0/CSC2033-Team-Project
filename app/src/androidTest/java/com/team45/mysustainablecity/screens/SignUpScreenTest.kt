package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.SignUpScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.lang.reflect.Field

/**
 * Instrumented UI tests for the [SignUpScreen].
 *
 * This suite validates the multi-step registration workflow, local validation logic,
 * and navigation transitions. It utilizes a real [AuthViewModel] to bypass MockK's
 * incompatibility with StateFlow on Android, using reflection for state injection.
 */
class SignUpScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var authViewModel: AuthViewModel
    private lateinit var mockPostRep: PostRep

    /**
     * Prepares the testing environment.
     * Uses a real ViewModel instance to ensure accurate observation of StateFlow properties.
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)
        mockPostRep = mockk(relaxed = true)
        
        // Real instance avoids IncompatibleClassChangeError during MockK proxying
        authViewModel = AuthViewModel(postRep = mockPostRep)
    }

    /**
     * Releases mock references to maintain test isolation.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    /**
     * Helper to update private MutableStateFlow fields in the real AuthViewModel instance.
     * Updates are performed on the main thread to ensure Compose correctly detects changes.
     */
    @Suppress("UNCHECKED_CAST")
    private fun <T> updatePrivateState(fieldName: String, value: T) {
        composeTestRule.runOnUiThread {
            val field: Field = AuthViewModel::class.java.getDeclaredField(fieldName)
            field.isAccessible = true
            val stateFlow = field.get(authViewModel) as MutableStateFlow<T>
            stateFlow.value = value
        }
        composeTestRule.waitForIdle()
    }

    // --- Step 1: Credentials Validation Tests ---

    /**
     * Verifies that clicking "Sign Up" with empty credentials triggers the
     * generic error message via the ViewModel's mapping logic.
     */
    @Test
    fun signup_empty_fields_trigger_local_validation_error() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click Sign Up button (refined selector to avoid header)
        composeTestRule.onNode(hasText("Sign Up", ignoreCase = true) and hasClickAction()).performClick()

        // Assert: Verify mapped state in the ViewModel
        composeTestRule.waitForIdle()
        val expectedError = "Something went wrong. Please try again."
        assertEquals(expectedError, authViewModel.errorState.value)
    }

    /**
     * Validates that mismatched email inputs trigger the appropriate mapping
     * to the generic error message.
     */
    @Test
    fun signup_mismatched_emails_trigger_local_validation_error() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Fill fields using index-based lookup to avoid UI tree separation issues
        val inputs = composeTestRule.onAllNodes(hasSetTextAction())
        inputs[0].performTextInput("user@test.com")    // Email
        inputs[1].performTextInput("wrong@test.com")   // Confirm Email
        inputs[2].performTextInput("Password123!")      // Password

        // Act
        composeTestRule.onNode(hasText("Sign Up", ignoreCase = true) and hasClickAction()).performClick()

        // Assert
        composeTestRule.waitForIdle()
        val expectedError = "Something went wrong. Please try again."
        assertEquals(expectedError, authViewModel.errorState.value)
    }

    /**
     * Confirms that the UI displays a loading indicator when the ViewModel
     * is in an active loading state.
     */
    @Test
    fun signup_shows_loading_state_when_isLoading_is_true() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Arrange: Inject loading state
        updatePrivateState("_isLoading", true)

        // Assert
        composeTestRule.onNodeWithText("Loading...", ignoreCase = true).assertIsDisplayed()
    }

    /**
     * Verifies that the UI transitions from Step 1 (Credentials) to Step 2 (Username)
     * upon successful authentication.
     */
    @Test
    fun signup_transitions_to_username_step_on_auth_success() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Initially on Step 1 (Header visible, but button excluded)
        composeTestRule.onNode(hasText("Sign Up", ignoreCase = true) and !hasClickAction()).assertIsDisplayed()

        // Act: Simulate authentication success
        updatePrivateState("_isAuthenticated", true)

        // Assert: Step 2 UI should appear
        composeTestRule.onNodeWithText("One more step!", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onAllNodes(hasSetTextAction())[0].assertIsDisplayed()
    }

    // --- Step 2: Username Validation Tests ---

    /**
     * Ensures that submitting a blank username in Step 2 triggers the validation
     * error mapping logic.
     */
    @Test
    fun username_step_empty_fields_trigger_local_validation_error() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Arrange: Move to Step 2
        updatePrivateState("_isAuthenticated", true)

        // Act: Click Continue with blank fields
        composeTestRule.onNode(hasText("Continue", ignoreCase = true) and hasClickAction()).performClick()

        // Assert
        composeTestRule.waitForIdle()
        val expectedError = "Something went wrong. Please try again."
        assertEquals(expectedError, authViewModel.errorState.value)
    }

    /**
     * Validates that mismatched username entries in Step 2 trigger the generic
     * error message mapping.
     */
    @Test
    fun username_step_mismatched_usernames_trigger_local_validation_error() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Arrange: Move to Step 2
        updatePrivateState("_isAuthenticated", true)

        // Fill username fields
        val inputs = composeTestRule.onAllNodes(hasSetTextAction())
        inputs[0].performTextInput("user1")
        inputs[1].performTextInput("user2")

        // Act
        composeTestRule.onNode(hasText("Continue", ignoreCase = true) and hasClickAction()).performClick()

        // Assert
        composeTestRule.waitForIdle()
        val expectedError = "Something went wrong. Please try again."
        assertEquals(expectedError, authViewModel.errorState.value)
    }

    // --- Navigation Tests ---

    /**
     * Validates that the application navigates to the Home screen once the entire
     * registration process (including username selection) is complete.
     */
    @Test
    fun signup_completion_navigates_to_home_on_operation_success() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Arrange: Move to Step 2
        updatePrivateState("_isAuthenticated", true)

        // Act: Simulate final success (username saved)
        updatePrivateState("_operationSuccess", true)

        // Assert: Verify navigation
        verify(timeout = 5000) {
            mockNavController.navigate(eq(Screen.Home.route), any<NavOptionsBuilder.() -> Unit>())
        }
    }

    /**
     * Ensures the footer link correctly redirects the user back to the Login screen.
     */
    @Test
    fun login_link_navigates_to_login_screen() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click "Login" link footer
        composeTestRule.onNodeWithText("Login", substring = true, ignoreCase = true).performClick()

        // Assert: Verify navigation
        verify(timeout = 5000) {
            mockNavController.navigate(eq(Screen.Login.route), any<NavOptionsBuilder.() -> Unit>())
        }
    }

    /**
     * Verifies that typing in a field clears the current error state.
     */
    @Test
    fun typing_in_fields_clears_error_state() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // 1. Arrange: Inject an error
        updatePrivateState("_errorState", "Some Error")

        // 2. Act: Type in the first field
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("a")

        // 3. Assert: clearError() should have been called, resulting in null state
        composeTestRule.waitForIdle()
        assertEquals(null, authViewModel.errorState.value)
    }

    /**
     * Specifically validates that a blank password triggers a validation error
     * even if emails are correctly filled.
     */
    @Test
    fun signup_blank_password_triggers_validation_error() {
        composeTestRule.setContent {
            SignUpScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        val inputs = composeTestRule.onAllNodes(hasSetTextAction())
        inputs[0].performTextInput("test@test.com") // Email
        inputs[1].performTextInput("test@test.com") // Confirm Email
        // Password left blank

        composeTestRule.onNode(hasText("Sign Up") and hasClickAction()).performClick()

        composeTestRule.waitForIdle()
        val expectedError = "Something went wrong. Please try again."
        assertEquals(expectedError, authViewModel.errorState.value)
    }
}
