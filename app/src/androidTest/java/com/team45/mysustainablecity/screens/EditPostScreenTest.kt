package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.navigation.testing.TestNavHostController
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.EditPostScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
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
 * Instrumented UI tests for the [EditPostScreen].
 *
 * Strategy: This suite utilizes real instances of [PostRep] and [DiscoverViewModel]
 * combined with a [TestNavHostController] to bypass Dalvik/ART proxy limitations
 * on the Android Emulator that frequently cause 'IncompatibleClassChangeError'
 * when faking StateFlow interfaces. Network calls are intercepted at the Ktor
 * level using [MockEngine].
 */
class EditPostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var realDiscoverViewModel: DiscoverViewModel
    private lateinit var dummyPost: Post

    // --- Test Data & Constants ---
    private companion object {
        const val POST_ID = "post-123"
        const val AUTHOR_ID = "author-123"
        const val USERNAME = "EcoWarrior"
        const val TEST_DATE = "2026-05-06"

        const val INITIAL_TITLE = "Old Title"
        const val INITIAL_BODY = "Old Body"

        const val BTN_SAVE = "Save"
    }

    @Before
    fun setup() {
        // 1. Setup MockEngine to provide a 'fake internet' for the real Repository
        val mockEngine = MockEngine { _ ->
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        // 2. Configure the Global Supabase Client to use the MockEngine
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = mockEngine
            install(Auth)
            install(Postgrest)
        }

        // 3. Initialize real business logic components
        val realPostRep = PostRep()
        realDiscoverViewModel = DiscoverViewModel(realPostRep)

        // 4. Create a concrete Post instance for the screen to render
        dummyPost = Post(
            id = POST_ID,
            authorId = AUTHOR_ID,
            username = USERNAME,
            timeAgo = TEST_DATE,
            title = INITIAL_TITLE,
            body = INITIAL_BODY,
            likes = 0,
            comments = 0,
            tags = emptyList(),
            hasImage = false,
            imageUrl = null,
            position = null
        )
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // --- Test Cases ---

    @Test
    fun editPostScreen_rendersExistingPostData() {
        // Arrange & Act
        composeTestRule.setContent {
            val navController = TestNavHostController(LocalContext.current)
            EditPostScreen(
                post = dummyPost,
                discoverViewModel = realDiscoverViewModel,
                navController = navController,
                padding = PaddingValues(0.dp)
            )
        }

        // Assert: Verify pre-filled data is visible
        composeTestRule.onNodeWithText(INITIAL_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(INITIAL_BODY).assertIsDisplayed()
    }

    @Test
    fun editPostScreen_saveButtonDisabled_whenTitleIsCleared() {
        // Arrange
        composeTestRule.setContent {
            val navController = TestNavHostController(LocalContext.current)
            EditPostScreen(
                post = dummyPost,
                discoverViewModel = realDiscoverViewModel,
                navController = navController,
                padding = PaddingValues(0.dp)
            )
        }

        // Act: Clear the title field
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        textFields[0].performTextClearance()

        // Assert: Button should be disabled per UI logic
        composeTestRule.onNodeWithText(BTN_SAVE).assertIsNotEnabled()
    }
}