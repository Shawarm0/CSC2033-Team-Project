package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.CreatePostScreen
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented tests for the [CreatePostScreen].
 *
 * This test suite verifies the UI behavior, form validation, and navigation logic
 * of the post creation screen. It ensures that fields are correctly validated,
 * dialogs are shown, and data from external sources (like the map) is handled.
 */
class CreatePostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realPostRep: PostRep
    private lateinit var realDiscoverViewModel: DiscoverViewModel

    /**
     * Initializes the test environment before each test case.
     * Mocks the [NavController] and [SupabaseClientProvider], and initializes
     * the [PostRep] and [DiscoverViewModel] used by the screen.
     */
    @Before
    fun setup() {
        val realSavedStateHandle = SavedStateHandle()
        val mockBackStackEntry = mockk<NavBackStackEntry>(relaxed = true)
        every { mockBackStackEntry.savedStateHandle } returns realSavedStateHandle

        mockNavController = mockk(relaxed = true)
        every { mockNavController.currentBackStackEntry } returns mockBackStackEntry
        every { mockNavController.previousBackStackEntry } returns mockBackStackEntry

        mockkObject(SupabaseClientProvider)
        val dummyClient = createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = MockEngine { respondOk() }
            install(Auth) {
                autoLoadFromStorage = false
                alwaysAutoRefresh = false
            }
        }
        every { SupabaseClientProvider.client } returns dummyClient

        realPostRep = PostRep()
        realDiscoverViewModel = DiscoverViewModel(realPostRep)
    }

    /**
     * Cleans up all mocks and static mocks after each test case.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    /**
     * Helper function to render the [CreatePostScreen] with the required dependencies.
     */
    private fun renderScreen() {
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = realDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }
    }

    /**
     * Verifies that the "Post" button is disabled by default when the title
     * and body fields are empty.
     */
    @Test
    fun postButtonIsDisabled_whenFieldsAreEmpty() {
        renderScreen()
        composeTestRule.onNodeWithText("Post").assertIsNotEnabled()
    }

    /**
     * Verifies that clicking the close icon triggers the navigation
     * to pop the back stack.
     */
    @Test
    fun clickingCloseIcon_navigatesBack() {
        renderScreen()
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        verify(exactly = 1) { mockNavController.popBackStack() }
    }

    /**
     * Verifies that clicking the image icon opens the dialog to add a photo.
     */
    @Test
    fun clickingImageIcon_showsImageSourceDialog() {
        renderScreen()
        composeTestRule.onNodeWithContentDescription("Add image").performClick()
        composeTestRule.onNodeWithText("Add a photo").assertIsDisplayed()
    }

    /**
     * Verifies that selecting a tag from the tag dialog updates the UI
     * to show the selected tag as a chip.
     */
    @Test
    fun clickingTag_updatesSelection() {
        renderScreen()

        // 1. Open the Tag Dialog via the bottom toolbar icon
        composeTestRule.onNodeWithContentDescription("Add tags").performClick()

        // 2. Find the tag by its display name (e.g., "Green Space")
        // Since I don't see the Tag enum file, we use substring to be safe
        composeTestRule.onNodeWithText("Green", substring = true, ignoreCase = true).performClick()

        // 3. Close the dialog
        composeTestRule.onNodeWithText("Done").performClick()

        // 4. Verify it's now visible as a Chip on the main screen
        composeTestRule.onNodeWithText("Green", substring = true, ignoreCase = true).assertIsDisplayed()
    }

    /**
     * Verifies that when a location is returned from the map via the [SavedStateHandle],
     * the coordinates are correctly displayed on the screen.
     */
    @Test
    fun whenLocationReturnedFromMap_showsLocationSelected() {
        val testLocation = com.google.android.gms.maps.model.LatLng(54.9783, -1.6178)

        // FIX: Match the key "picked_location" from your LaunchedEffect
        val savedStateHandle = mockNavController.currentBackStackEntry?.savedStateHandle
        savedStateHandle?.set("picked_location", testLocation)

        renderScreen()

        // FIX: Look for the formatted coordinates used in LocationPreviewCard
        composeTestRule.onNodeWithText("54.9783", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("-1.6178", substring = true).assertIsDisplayed()
    }

    /**
     * Verifies that the "Post" button is enabled once both the title
     * and body fields have been filled with text.
     */
    @Test
    fun postButtonIsEnabled_whenTitleAndBodyHaveText() {
        renderScreen()

        // Using substring search for "Title" and "What's happening" hints
        composeTestRule.onNodeWithText("Title").performTextInput("Fix Pothole")
        composeTestRule.onNodeWithText("What's happening", substring = true).performTextInput("Big pothole on Main St")

        composeTestRule.onNodeWithText("Post").assertIsEnabled()
    }
}