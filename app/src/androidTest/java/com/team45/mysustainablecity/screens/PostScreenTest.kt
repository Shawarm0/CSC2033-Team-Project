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

/** Instrumented UI tests for the [PostScreen] composable, verifying post detail rendering and interactions. */
class PostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavHostController
    private lateinit var realPostRep: PostRep
    private lateinit var realDiscoverViewModel: DiscoverViewModel
    private var mockMapViewModel = mockk<MapViewModel>(relaxed = true)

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

    @After
    fun tearDown() {
        unmockkAll()
    }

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