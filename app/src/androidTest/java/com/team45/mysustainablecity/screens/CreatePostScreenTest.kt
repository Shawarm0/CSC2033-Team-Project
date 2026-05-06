package com.team45.mysustainablecity.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.ui.screens.CreatePostScreen
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for the [CreatePostScreen] composable, verifying form fields and tag selection. */
class CreatePostScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realPostRep: PostRep
    private lateinit var realDiscoverViewModel: DiscoverViewModel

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

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun renderScreen() {
        composeTestRule.setContent {
            CreatePostScreen(
                discoverViewModel = realDiscoverViewModel,
                navController = mockNavController,
                padding = PaddingValues(0.dp)
            )
        }
    }

    @Test
    fun postButtonIsDisabled_whenFieldsAreEmpty() {
        renderScreen()
        composeTestRule.onNodeWithText("Post").assertIsNotEnabled()
    }

    @Test
    fun clickingCloseIcon_navigatesBack() {
        renderScreen()
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        verify(exactly = 1) { mockNavController.popBackStack() }
    }

    @Test
    fun clickingImageIcon_showsImageSourceDialog() {
        renderScreen()
        composeTestRule.onNodeWithContentDescription("Add image").performClick()
        composeTestRule.onNodeWithText("Add a photo").assertIsDisplayed()
    }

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

    @Test
    fun postButtonIsEnabled_whenTitleAndBodyHaveText() {
        renderScreen()

        // Using substring search for "Title" and "What's happening" hints
        composeTestRule.onNodeWithText("Title").performTextInput("Fix Pothole")
        composeTestRule.onNodeWithText("What's happening", substring = true).performTextInput("Big pothole on Main St")

        composeTestRule.onNodeWithText("Post").assertIsEnabled()
    }
}