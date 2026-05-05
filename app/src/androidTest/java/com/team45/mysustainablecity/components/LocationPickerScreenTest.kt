package com.team45.mysustainablecity.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavController
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.ui.components.LocationPickerScreen
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the [LocationPickerScreen].
 *
 * Validates:
 * 1. The UI overlays (instructions, coordinate readout, buttons) render correctly.
 * 2. Tapping the "Cancel" button navigates back without returning a location.
 * 3. Tapping the "Confirm" button returns the selected LatLng and navigates back.
 */
class LocationPickerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun locationPicker_rendersUiOverlays_successfully() {
        // Arrange
        val mockNavController = mockk<NavController>(relaxed = true)
        val initialPos = LatLng(54.9783, -1.6178) // Newcastle

        composeTestRule.setContent {
            LocationPickerScreen(
                navController = mockNavController,
                initialPosition = initialPos,
                onLocationSelected = {}
            )
        }

        // Assert: Verify the instructional text is visible
        composeTestRule.onNodeWithText("Move map to place pin").assertIsDisplayed()

        // Assert: Verify the Confirm button is visible
        composeTestRule.onNodeWithText("Confirm location").assertIsDisplayed()

        // Assert: Verify the Cancel (X) button is visible
        composeTestRule.onNodeWithContentDescription("Cancel").assertIsDisplayed()

        // Assert: Verify the coordinate readout formats and displays correctly
        val expectedCoordinateString = "54.97830, -1.61780"
        composeTestRule.onNodeWithText(expectedCoordinateString).assertIsDisplayed()
    }

    @Test
    fun locationPicker_cancelButton_popsBackStackWithoutCallback() {
        // Arrange
        val mockNavController = mockk<NavController>(relaxed = true)
        var returnedLocation: LatLng? = null

        composeTestRule.setContent {
            LocationPickerScreen(
                navController = mockNavController,
                onLocationSelected = { returnedLocation = it }
            )
        }

        // Act: Tap the 'X' cancel button
        composeTestRule.onNodeWithContentDescription("Cancel").performClick()

        // Assert 1: The callback should NOT have been triggered
        assertNull("Callback was triggered when it shouldn't have been", returnedLocation)

        // Assert 2: The navigation controller should pop the back stack
        verify(exactly = 1) { mockNavController.popBackStack() }
    }

    @Test
    fun locationPicker_confirmButton_triggersCallbackAndPopsBackStack() {
        // Arrange
        val mockNavController = mockk<NavController>(relaxed = true)
        val initialPos = LatLng(54.9783, -1.6178)
        var returnedLocation: LatLng? = null

        composeTestRule.setContent {
            LocationPickerScreen(
                navController = mockNavController,
                initialPosition = initialPos,
                onLocationSelected = { returnedLocation = it }
            )
        }

        // Act: Tap the Confirm button
        composeTestRule.onNodeWithText("Confirm location").performClick()

        // Assert 1: The callback should catch the correct coordinates
        assertEquals(initialPos, returnedLocation)

        // Assert 2: The navigation controller should pop the back stack
        verify(exactly = 1) { mockNavController.popBackStack() }
    }
}