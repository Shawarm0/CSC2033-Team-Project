package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.ui.screens.CreatePostScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for [CreatePostScreen].
 *
 * This test suite validates the composition and interaction logic of the post creation flow, specifically ensuring:
 * 1. Form validation dynamically enables/disables the submission button based on required fields.
 * 2. Bottom sheet dialogs for image selection trigger correctly and can be dismissed.
 * 3. Successful submissions correctly route data to the ViewModel and trigger back navigation.
 */
class CreatePostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var mockDiscoverViewModel: DiscoverViewModel

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)
        mockDiscoverViewModel = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // Validation & State Tests
    // ---------------------------------------------------------------------------

    @Test
    fun postButtonIsDisabled_whenFieldsAreEmpty() {
        // Arrange
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Assert
        composeTestRule.onNodeWithText("Post").assertIsNotEnabled()
    }

    @Test
    fun postButtonIsEnabled_whenTitleAndBodyHaveText() {
        // Arrange
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("A new park!")
        composeTestRule.onAllNodes(hasSetTextAction())[1].performTextInput("They are building a new park downtown.")

        // Assert
        composeTestRule.onNodeWithText("Post").assertIsEnabled()
    }

    // ---------------------------------------------------------------------------
    // Dialog & UI Interaction Tests
    // ---------------------------------------------------------------------------

    @Test
    fun clickingImageIcon_showsImageSourceDialog() {
        // Arrange
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("Add image").performClick()

        // Assert
        composeTestRule.onNodeWithText("Add a photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Take a photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Choose from gallery").assertIsDisplayed()
    }

    @Test
    fun clickingCancelOnImageDialog_dismissesDialog() {
        // Arrange
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("Add image").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()

        // Assert
        composeTestRule.onNodeWithText("Take a photo").assertDoesNotExist()
    }

    // ---------------------------------------------------------------------------
    // Navigation & Submission Tests
    // ---------------------------------------------------------------------------

    @Test
    fun submittingPost_callsViewModelAndNavigatesBack() {
        // Arrange
        val testTitle = "Fix this pothole"
        val testBody = "It is damaging cars on Main St."

        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput(testTitle)
        composeTestRule.onAllNodes(hasSetTextAction())[1].performTextInput(testBody)
        composeTestRule.onNodeWithText("Post").performClick()

        // Assert
        verify(exactly = 1) {
            mockDiscoverViewModel.createPost(
                title = testTitle,
                body = testBody,
                imageUri = any(),
                position = any(),
                context = any()
            )
        }
        verify(exactly = 1) { mockNavController.popBackStack() }
    }

    @Test
    fun clickingCloseIcon_navigatesBack() {
        // Arrange
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = mockDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("Close").performClick()

        // Assert
        verify(exactly = 1) { mockNavController.popBackStack() }
    }
}