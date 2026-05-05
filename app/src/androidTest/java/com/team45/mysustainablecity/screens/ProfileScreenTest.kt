package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.ProfileScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import com.team45.mysustainablecity.viewmodel.ThemeViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for [ProfileScreen].
 *
 * This test suite validates the composition and interaction logic of the profile view, ensuring:
 * 1. User profile data (e.g., username, avatar) and standard menu items render correctly.
 * 2. The logout flow correctly executes state callbacks and triggers the appropriate back-stack navigation.
 *
 * Note: Native instances of the data layer ([PostRep] and [AuthViewModel]) are utilized to bypass
 * Dalvik limitations regarding StateFlow proxy generation on Android emulators.
 */
class ProfileScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAuthViewModel: AuthViewModel
    private val mockThemeViewModel = mockk<ThemeViewModel>(relaxed = true)

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        val realPostRep = PostRep()
        realAuthViewModel = AuthViewModel(postRep = realPostRep)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

    @Test
    fun rendersUserDataAndMenuItems_successfully() {
        // Arrange
        val testUsername = "EcoChampion"

        composeTestRule.setContent {
            ProfileScreen(
                navController = mockNavController,
                authViewModel = realAuthViewModel,
                onLogOut = {},
                themeViewModel = mockThemeViewModel,
            )
        }

        // Assert
        composeTestRule.onNodeWithText(testUsername).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Profile picture").assertIsDisplayed()
        composeTestRule.onNodeWithText("Account").assertIsDisplayed()
        composeTestRule.onNodeWithText("Posts").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Interaction & Navigation Tests
    // ---------------------------------------------------------------------------

    @Test
    fun clickingLogout_triggersCallbackAndNavigatesToLogin() {
        // Arrange
        var logOutCallbackTriggered = false

        composeTestRule.setContent {
            ProfileScreen(
                navController = mockNavController,
                authViewModel = realAuthViewModel,
                onLogOut = { logOutCallbackTriggered = true },
                themeViewModel = mockThemeViewModel,
            )
        }

        // Act
        composeTestRule.onNodeWithText("Log Out").performScrollTo().performClick()

        // Assert
        assert(logOutCallbackTriggered) { "The onLogOut callback was not triggered upon clicking Log Out." }
        verify(exactly = 1) {
            mockNavController.navigate(
                route = Screen.Login.route,
                builder = any()
            )
        }
    }
}