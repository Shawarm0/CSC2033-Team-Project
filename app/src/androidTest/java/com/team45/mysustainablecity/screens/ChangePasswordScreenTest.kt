package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.ChangePasswordScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the [ChangePasswordScreen].
 *
 * This suite validates the rendering of password input fields, state validation
 * (e.g., password mismatch errors), and user interactions. It uses a MockEngine
 * to bypass live network calls and a Spy on [AuthViewModel] to verify business
 * logic execution without risking Dalvik proxy-generation crashes.
 */
class ChangePasswordScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAuthViewModel: AuthViewModel

    // --- Constants & Test Data ---
    private companion object {
        // UI Labels & Descriptions
        const val LABEL_CURRENT_PASS = "Current Password"
        const val LABEL_NEW_PASS = "New Password"
        const val LABEL_CONFIRM_PASS = "Confirm New Password"
        const val BTN_UPDATE_PASSWORD = "Update Password"
        const val DESC_BACK_BUTTON = "Back"
        const val MSG_PASSWORD_MISMATCH = "Passwords do not match"

        // Input Data
        const val TEST_OLD_PASS = "OldPassword123"
        const val TEST_NEW_PASS = "MatchingPassword123!"
        const val TEST_MISMATCH_PASS = "DifferentPassword!!"
    }

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        // Setup Mock Supabase Client to intercept auth network requests
        val mockEngine = MockEngine { _ ->
            respond(
                content = "{}",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        mockkObject(SupabaseClientProvider)
        val dummyClient = createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = mockEngine
            install(Auth)
        }
        every { SupabaseClientProvider.client } returns dummyClient

        // Instantiate REAL objects wrapped in a Spy to track function calls natively
        val realPostRep = PostRep()
        realAuthViewModel = spyk(AuthViewModel(postRep = realPostRep))
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // --- Helper Methods ---

    /**
     * Renders the ChangePasswordScreen to reduce boilerplate across test cases.
     */
    private fun renderScreen() {
        composeTestRule.setContent {
            ChangePasswordScreen(mockNavController, realAuthViewModel)
        }
    }

    // --- Test Cases ---

    @Test
    fun changePasswordScreen_rendersInputFieldsAndButtons() {
        // Act
        renderScreen()

        // Assert
        composeTestRule.onNodeWithText(LABEL_CURRENT_PASS).assertIsDisplayed()
        composeTestRule.onNodeWithText(LABEL_NEW_PASS).assertIsDisplayed()
        composeTestRule.onNodeWithText(LABEL_CONFIRM_PASS).assertIsDisplayed()
        composeTestRule.onNodeWithText(BTN_UPDATE_PASSWORD).assertIsDisplayed()
    }

    @Test
    fun changePasswordScreen_saveButtonDisabled_whenPasswordsDoNotMatch() {
        // Arrange
        renderScreen()

        // Act: Input mismatched passwords into the respective fields
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        textFields[0].performTextInput(TEST_OLD_PASS)
        textFields[1].performTextInput(TEST_NEW_PASS)
        textFields[2].performTextInput(TEST_MISMATCH_PASS)

        // Assert: Update button should be disabled and error message should display
        composeTestRule.onNodeWithText(BTN_UPDATE_PASSWORD).assertIsNotEnabled()
        composeTestRule.onNodeWithText(MSG_PASSWORD_MISMATCH).assertIsDisplayed()
    }

    @Test
    fun changePasswordScreen_clickingSave_callsViewModelWithCorrectArguments() {
        // Arrange
        renderScreen()

        // Act: Input valid, matching passwords
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        textFields[0].performTextInput(TEST_OLD_PASS)
        textFields[1].performTextInput(TEST_NEW_PASS)
        textFields[2].performTextInput(TEST_NEW_PASS)

        composeTestRule.waitForIdle() // Ensure Compose UI state registers the inputs
        composeTestRule.onNodeWithText(BTN_UPDATE_PASSWORD).performClick()

        // Assert: Verify ViewModel invocation with the exact string arguments
        verify(exactly = 1) {
            realAuthViewModel.updatePassword(
                currentPassword = TEST_OLD_PASS,
                newPassword = TEST_NEW_PASS
            )
        }
    }

    @Test
    fun changePasswordScreen_clickingBackArrow_navigatesUp() {
        // Arrange
        renderScreen()

        // Act
        composeTestRule.onNodeWithContentDescription(DESC_BACK_BUTTON).performClick()

        // Assert
        verify(exactly = 1) { mockNavController.popBackStack() }
    }
}