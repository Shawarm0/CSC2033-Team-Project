package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.team45.mysustainablecity.data.classes.PostDetails
import com.team45.mysustainablecity.data.classes.PostInfo
import com.team45.mysustainablecity.data.classes.Username
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.PostScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import com.team45.mysustainablecity.viewmodel.MapViewModel
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented tests for the [PostScreen].
 *
 * This test suite verifies the UI behavior and state rendering of the post details screen.
 * It ensures that post information is correctly loaded and displayed, comments can be
 * submitted, and navigation triggers are correctly handled.
 */
class PostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavHostController
    private lateinit var realPostRep: PostRep
    private lateinit var realDiscoverViewModel: DiscoverViewModel
    private var mockMapViewModel = mockk<MapViewModel>(relaxed = true)

    /**
     * Initializes the test environment before each test case.
     * Sets up a mock [NavHostController], a real [PostRep], and a [DiscoverViewModel]
     * with pre-loaded post data.
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        realPostRep = PostRep()

        val fakePostInfo = PostInfo(
            post = PostDetails(
                postId = "test_post_123",
                authorId = "user123",
                title = "VERIFIED_LOADED_TITLE",
                content = "Verified Content",
                createdAt = "2024-05-01T12:00:00Z",
                expiresAt = null,
                updatedAt = null,
                hasLocation = false,
                status = "approved"
            ),
            likeCount = 0,
            commentCount = 0,
            tags = emptyList(),
            images = emptyList(),
            location = null,
            username = Username("TestUser")
        )

        realPostRep.posts.value = listOf(fakePostInfo)
        realDiscoverViewModel = DiscoverViewModel(postRep = realPostRep)
    }

    /**
     * Cleans up all mocks and static mocks after each test case.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    /**
     * Verifies that the [PostScreen] correctly renders post details (title and content)
     * when a valid post ID is provided.
     */
    @Test
    fun postScreen_rendersPostDetails_successfully() {
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp),
                mapViewModel = mockMapViewModel
            )
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("VERIFIED_LOADED_TITLE").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("VERIFIED_LOADED_TITLE").assertIsDisplayed()
        composeTestRule.onNodeWithText("Verified Content").assertIsDisplayed()
    }

    /**
     * Verifies that submitting a comment on the [PostScreen] correctly clears
     * the comment input field.
     */
    @Test
    fun submittingComment_clearsTextField() {
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp),
                mapViewModel = mockMapViewModel
            )
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("VERIFIED_LOADED_TITLE").fetchSemanticsNodes().isNotEmpty()
        }

        val commentInput = composeTestRule.onNodeWithText("Add a comment…")
        commentInput.performTextInput("Great initiative!")
        composeTestRule.onNodeWithContentDescription("Send comment").performClick()

        composeTestRule.onNodeWithText("Great initiative!").assertDoesNotExist()
        composeTestRule.onNodeWithText("Add a comment…").assertIsDisplayed()
    }

    /**
     * Verifies that clicking the back button on the [PostScreen]
     * correctly triggers the navigation to pop the back stack.
     */
    @Test
    fun clickingBackButton_navigatesBackwards() {
        composeTestRule.setContent {
            PostScreen(
                discoverViewModel = realDiscoverViewModel,
                innerNavController = mockNavController,
                postID = "test_post_123",
                paddingValues = PaddingValues(0.dp),
                mapViewModel = mockMapViewModel
            )
        }
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        verify(exactly = 1) { mockNavController.popBackStack() }
    }
}