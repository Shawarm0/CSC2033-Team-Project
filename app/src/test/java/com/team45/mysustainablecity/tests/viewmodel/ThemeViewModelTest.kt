package com.team45.mysustainablecity.tests.viewmodel

import android.content.SharedPreferences
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.team45.mysustainablecity.viewmodel.AppTheme
import com.team45.mysustainablecity.viewmodel.ThemeViewModel
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Unit tests for [ThemeViewModel].
 *
 * Validates:
 * 1. The ViewModel correctly reads the initial theme from SharedPreferences.
 * 2. It gracefully falls back to the default theme if no preference is saved.
 * 3. Updating the theme updates the Compose state and persists the choice to storage.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ThemeViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var themeViewModel: ThemeViewModel
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    private val testDispatcher = UnconfinedTestDispatcher()

    /**
     * Initializes the test environment, mocking [SharedPreferences] and its editor.
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // 1. Mock SharedPreferences and its Editor
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        // 2. Set up the SharedPreferences Editor chain
        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putString(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
    }

    /**
     * Cleans up the test environment by resetting the coroutine dispatcher and clearing mocks.
     */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    /**
     * Verifies that the ViewModel correctly loads the saved theme from [SharedPreferences]
     * during its initialization.
     */
    @Test
    fun `init loads saved theme from SharedPreferences`() {
        // Arrange: Simulate that the user previously saved "OCEAN"
        every { mockPrefs.getString("selected_theme", any()) } returns AppTheme.OCEAN.name

        // Act: Initialize the ViewModel
        themeViewModel = ThemeViewModel(mockPrefs)

        // Assert: Verify the ViewModel loaded the saved theme
        assertEquals(AppTheme.OCEAN, themeViewModel.currentTheme)
    }

    /**
     * Verifies that the ViewModel defaults to [AppTheme.SUSTAINABLE] when no
     * theme preference is found in [SharedPreferences].
     */
    @Test
    fun `init defaults to SUSTAINABLE when no theme is saved`() {
        // Arrange: Simulate a fresh app install where no theme is saved yet
        every { mockPrefs.getString("selected_theme", any()) } returns null

        // Act: Initialize the ViewModel
        themeViewModel = ThemeViewModel(mockPrefs)

        // Assert: Verify it safely fell back to the default
        assertEquals(AppTheme.SUSTAINABLE, themeViewModel.currentTheme)
    }

    /**
     * Verifies that updating the theme correctly changes the ViewModel's state
     * and persists the new selection to [SharedPreferences].
     */
    @Test
    fun `setTheme updates UI state and saves to SharedPreferences`() {
        // Arrange: Start with the default setup
        every { mockPrefs.getString("selected_theme", any()) } returns AppTheme.SUSTAINABLE.name
        themeViewModel = ThemeViewModel(mockPrefs)

        // Act: User selects the MIDNIGHT theme
        themeViewModel.setTheme(AppTheme.MIDNIGHT)

        // Assert 1: Verify the Compose state was updated for the UI
        assertEquals(AppTheme.MIDNIGHT, themeViewModel.currentTheme)

        // Assert 2: Verify the exact key and value were saved to SharedPreferences
        verify(exactly = 1) {
            mockEditor.putString("selected_theme", AppTheme.MIDNIGHT.name)
        }
        verify(exactly = 1) {
            mockEditor.apply()
        }
    }
}