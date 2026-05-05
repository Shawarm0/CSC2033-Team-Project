package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.DiscoverScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode

/**
 * Instrumented UI tests for [DiscoverScreen].
 *
 * This test suite utilizes native instances of the data layer ([PostRep] and [DiscoverViewModel])
 * to bypass Android Dalvik limitations regarding StateFlow proxy generation.
 * * It validates:
 * 1. The correct rendering of empty states when no feed data is available.
 * 2. The presence and composition of static UI elements (e.g., filter chips).
 * 3. User interaction routing, specifically via the Floating Action Button.
 */
class DiscoverScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realDiscoverViewModel: DiscoverViewModel

    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        // Utilize real instances to prevent testing framework proxy crashes on Android emulators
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
    fun emptyFeed_displaysNoPostsMessage() {
        // Arrange
        composeTestRule.setContent {
            DiscoverScreen(
                padding = PaddingValues(0.dp),
                navController = mockNavController,
                discoverViewModel = realDiscoverViewModel
            )
        }

        // Assert
        composeTestRule.onNodeWithText("No posts match the selected filters.").assertIsDisplayed()
    }

    @Test
    fun filterChips_areDisplayedOnScreen() {
        // Arrange
        composeTestRule.setContent {
            DiscoverScreen(
                padding = PaddingValues(0.dp),
                navController = mockNavController,
                discoverViewModel = realDiscoverViewModel
            )
        }

        // Find the horizontally scrollable container (your LazyRow)
        val chipList = composeTestRule.onNode(hasScrollToNodeAction())

        // Act & Assert: Issue
        chipList.performScrollToNode(hasText("Issue"))
        composeTestRule.onNodeWithText("Issue").assertIsDisplayed()

        // Act & Assert: Bike Rack
        chipList.performScrollToNode(hasText("Bike Rack"))
        composeTestRule.onNodeWithText("Bike Rack").assertIsDisplayed()

        // Act & Assert: Electric Charger
        chipList.performScrollToNode(hasText("Electric Charger"))
        composeTestRule.onNodeWithText("Electric Charger").assertIsDisplayed()

        // Act & Assert: Green Space
        chipList.performScrollToNode(hasText("Green Space"))
        composeTestRule.onNodeWithText("Green Space").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Navigation & Interaction Tests
    // ---------------------------------------------------------------------------

    @Test
    fun clickingFab_navigatesToCreatePostScreen() {
        // Arrange
        composeTestRule.setContent {
            DiscoverScreen(
                padding = PaddingValues(0.dp),
                navController = mockNavController,
                discoverViewModel = realDiscoverViewModel
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("Create post").performClick()

        // Assert
        verify(exactly = 1) { mockNavController.navigate(Screen.CreatePost.route) }
    }
}