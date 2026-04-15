package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.PostScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for [PostScreen].
 *
 * This test suite validates the composition and interactivity of the detailed post view, ensuring:
 * 1. Post content (title, description) renders correctly utilizing component fallbacks.
 * 2. Interactive elements like the "Upvote/Like" button dynamically update local state.
 * 3. The comment text field handles user input and clears upon submission.
 * 4. Top-bar navigation executes back-stack routing correctly.
 *
 * Note: Native instances of [DiscoverViewModel] and [PostRep] are utilized to bypass
 * Dalvik VM limitations regarding StateFlow proxy generation on Android emulators.
 */
class PostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavHostController
    private lateinit var realDiscoverViewModel: DiscoverViewModel

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        val realPostRep = PostRep()
        realDiscoverViewModel = DiscoverViewModel(postRep = realPostRep)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

    @Test
    fun postScreen_rendersPostDetails_successfully() {
        // Arrange
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp)
            )
        }

        // Assert
        composeTestRule.onNodeWithText("Such a beautiful park").assertIsDisplayed()
        composeTestRule.onNodeWithText("Park near estate. A beautiful place to take your kids. Had a great time here last night.").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Interaction Tests
    // ---------------------------------------------------------------------------

    @Test
    fun clickingLikeButton_incrementsLikeCountOnScreen() {
        // Arrange
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp)
            )
        }

        composeTestRule.onNodeWithText("0").assertIsDisplayed()

        // Act
        composeTestRule.onNodeWithContentDescription("Like").performClick()

        // Assert
        composeTestRule.onNodeWithText("1").assertIsDisplayed()
    }

    @Test
    fun submittingComment_clearsTextField() {
        // Arrange
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp)
            )
        }

        val commentInput = composeTestRule.onNodeWithText("Add a comment…")

        // Act
        commentInput.performTextInput("This is a fantastic initiative!")
        composeTestRule.onNodeWithContentDescription("Send comment").performClick()

        // Assert
        composeTestRule.onNodeWithText("This is a fantastic initiative!").assertDoesNotExist()
        composeTestRule.onNodeWithText("Add a comment…").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Navigation Tests
    // ---------------------------------------------------------------------------

    @Test
    fun clickingBackButton_navigatesBackwards() {
        // Arrange
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        // Assert
        verify(exactly = 1) { mockNavController.popBackStack() }
    }
}