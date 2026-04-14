package com.team45.mysustainablecity.tests.screens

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
 * UI tests for [LoginScreen].
 * This suite validates the user interface behavior, input validation, and
 * navigation logic for the login workflow using Jetpack Compose Testing APIs.
 */
class LoginScreenTest {

    // Rule to initialize the Compose testing environment
    @get:Rule
    val composeTestRule = createComposeRule()

    // Mocked dependencies
    private lateinit var mockNavController: NavController
    private lateinit var authViewModel: AuthViewModel
    private lateinit var mockPostRep: PostRep

    /**
     * Prepares the test environment before each UI test.
     * Initializes mocks for navigation and repositories to isolate the UI layer.
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)
        mockPostRep = mockk(relaxed = true)

        // Initialize the ViewModel with a mocked repository to prevent network calls
        authViewModel = AuthViewModel(postRep = mockPostRep)
    }

    /**
     * Cleans up the test environment after each test.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `empty fields show generic error message when login is clicked`() {
        // Arrange: Set up the screen
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click the login button without entering credentials
        composeTestRule.onNode(hasText("Login") and hasClickAction()).performClick()

        // Assert: Wait for and verify the generic error message emitted by AuthViewModel
        composeTestRule.waitUntil(3000) {
            composeTestRule
                .onAllNodesWithText("Something went wrong. Please try again.", ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Something went wrong. Please try again.", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `populated fields do not trigger blank field validation error`() {
        // Arrange: Set up the screen
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Enter valid format data into text fields
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())

        if (textFields.fetchSemanticsNodes().isNotEmpty()) {
            textFields[0].performTextInput("test@example.com")
            if (textFields.fetchSemanticsNodes().size > 1) {
                textFields[1].performTextInput("password123")
            }
        }

        composeTestRule.onNode(hasText("Login") and hasClickAction()).performClick()

        // Assert: Verify specific local validation errors are not displayed
        composeTestRule.onNodeWithText("Email and password cannot be blank").assertDoesNotExist()
    }

    @Test
    fun `clicking Sign Up button navigates user to registration screen`() {
        // Arrange: Set up the screen
        composeTestRule.setContent {
            LoginScreen(navController = mockNavController, authViewModel = authViewModel)
        }

        // Act: Click the navigation link
        composeTestRule.onNodeWithText("Sign Up", substring = true).performClick()

        // Assert: Verify the NavController received the correct destination route
        verify(exactly = 1) { mockNavController.navigate(Screen.SignUp.route) }
    }
}