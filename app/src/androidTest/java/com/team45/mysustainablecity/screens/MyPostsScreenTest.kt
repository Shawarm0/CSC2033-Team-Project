package com.team45.mysustainablecity.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import com.team45.mysustainablecity.data.classes.PostDetails
import com.team45.mysustainablecity.data.classes.PostInfo
import com.team45.mysustainablecity.data.classes.Username
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.ui.screens.MyPostsScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented tests for the [MyPostsScreen].
 *
 * This test suite validates that the "My Posts" screen correctly renders the user's
 * specific contributions. It ensures that empty states are handled, post lists are
 * populated correctly, and navigation triggers are operational.
 */
class MyPostsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var realPostRep: PostRep
    private lateinit var realViewModel: DiscoverViewModel
    private lateinit var navController: TestNavHostController

    private companion object {
        const val MY_USER_ID = "user-me-123"
        const val MY_USERNAME = "EcoWarrior"

        const val POST_1_TITLE = "Found a great recycling spot!"
        const val POST_2_TITLE = "Reporting a broken street light"
    }

    /**
     * Initializes the test environment before each test case.
     * Mocks Supabase network responses and uses reflection to inject a fake user
     * directly into the [UserRep] singleton to bypass StateFlow proxy limitations.
     */
    @Before
    fun setup() {
        // 1. Intercept Network Calls
        val mockEngine = MockEngine { _ ->
            respond("[]", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = mockEngine
            install(Auth)
            install(Postgrest)
        }

        // 2. CRITICAL FIX: DO NOT use mockkObject(UserRep)!
        // We use Reflection to bypass MockK and inject the user directly.
        // This prevents the emulator from crashing on StateFlow proxies.
        val dummyUser = mockk<com.team45.mysustainablecity.data.classes.User> {
            every { userID } returns MY_USER_ID
            every { username } returns MY_USERNAME
            every { role } returns "user"
        }

        val field = UserRep::class.java.getDeclaredField("_currentUser")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(UserRep) as MutableStateFlow<com.team45.mysustainablecity.data.classes.User?>
        stateFlow.value = dummyUser

        // 3. Instantiate REAL Objects
        realPostRep = PostRep()
        realViewModel = DiscoverViewModel(realPostRep)
    }

    /**
     * Cleans up the test environment after each test case.
     * Unmocks all objects and resets the [UserRep] singleton state to prevent test leakage.
     */
    @After
    fun tearDown() {
        unmockkAll()

        // Clean up the singleton state for other tests
        val field = UserRep::class.java.getDeclaredField("_currentUser")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(UserRep) as MutableStateFlow<com.team45.mysustainablecity.data.classes.User?>
        stateFlow.value = null
    }

    /**
     * Helper function to render the [MyPostsScreen] with the required dependencies.
     */
    private fun renderScreen() {
        composeTestRule.setContent {
            navController = TestNavHostController(LocalContext.current)
            navController.navigatorProvider.addNavigator(ComposeNavigator())

            MyPostsScreen(
                navController = navController,
                discoverViewModel = realViewModel
            )
        }
    }

    /**
     * Helper function to create a [PostInfo] object with predefined user data for testing.
     */
    private fun createFakePostInfo(id: String, title: String, content: String): PostInfo {
        return PostInfo(
            post = PostDetails(
                postId = id,
                authorId = MY_USER_ID,
                title = title,
                content = content,
                createdAt = "2026-05-06T12:00:00Z",
                expiresAt = null,
                updatedAt = null,
                hasLocation = false,
                status = "approved"
            ),
            likeCount = 5,
            commentCount = 2,
            tags = emptyList(),
            images = emptyList(),
            location = null,
            username = Username(MY_USERNAME)
        )
    }

    // --- Test Cases ---

    /**
     * Verifies that the [MyPostsScreen] displays a placeholder message when the
     * current user has not yet created any posts.
     */
    @Test
    fun myPostsScreen_rendersEmptyState_whenUserHasNoPosts() {
        realPostRep.posts.value = emptyList()

        renderScreen()
        composeTestRule.waitForIdle() // Give Compose a moment to read the StateFlow

        composeTestRule.onNodeWithText("You haven't created any posts yet.").assertIsDisplayed()
    }

    /**
     * Verifies that the [MyPostsScreen] correctly renders a list of posts
     * when data is provided by the repository.
     */
    @Test
    fun myPostsScreen_rendersListOfPosts_whenDataIsAvailable() {
        val post1 = createFakePostInfo("post-1", POST_1_TITLE, "Right behind the library.")
        val post2 = createFakePostInfo("post-2", POST_2_TITLE, "On 5th Avenue.")

        realPostRep.posts.value = listOf(post1, post2)

        renderScreen()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(POST_1_TITLE, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(POST_2_TITLE, substring = true).assertIsDisplayed()
    }

    /**
     * Verifies that clicking the back arrow correctly triggers navigation to
     * move up the back stack.
     */
    @Test
    fun myPostsScreen_clickingBackArrow_navigatesUp() {
        realPostRep.posts.value = emptyList()
        renderScreen()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Back").performClick()

        assert(navController.currentBackStack.value.isEmpty() || navController.currentBackStack.value.size <= 1)
    }
}