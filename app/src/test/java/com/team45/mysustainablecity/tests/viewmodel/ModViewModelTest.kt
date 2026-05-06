package com.team45.mysustainablecity.tests.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import android.util.Log
import app.cash.turbine.test
import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.reps.ModRep
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.viewmodel.ModViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [ModViewModel].
 * * This test suite verifies the behavior of the moderation view model, specifically
 * ensuring that moderation history is loaded correctly and that the UI loading states
 * accurately reflect ongoing background operations.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ModViewModelTest {

    // Swaps the Architecture Components background executor with a synchronous one for testing LiveData/StateFlow
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // The system under test (SUT)
    private lateinit var viewModel: ModViewModel

    // Mocked dependencies
    private val mockPostRep = mockk<PostRep>(relaxed = true)
    private val mockModRep = mockk<ModRep>(relaxed = true)

    // Fake state flows to simulate emissions from the repository layer
    private val fakeModerationHistoryFlow = MutableStateFlow<List<Moderation>>(emptyList())

    // Test dispatcher that runs coroutines eagerly for simplified testing
    private val testDispatcher = UnconfinedTestDispatcher()

    /**
     * Prepares the test environment before each test runs.
     * Replaces the main coroutine dispatcher and mocks necessary Android components.
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Log to prevent RuntimeExceptions in the local JVM test environment
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Define default behavior for properties accessed during ViewModel initialization
        every { mockModRep.moderationHistory } returns fakeModerationHistoryFlow
    }

    /**
     * Cleans up the test environment after each test runs.
     * Resets coroutine dispatchers and clears all MockK mocks to prevent test pollution.
     */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    /**
     * Verifies that the ViewModel automatically starts collecting moderation history
     * from the repository upon initialization.
     */
    @Test
    fun `ViewModel init block automatically collects moderation history from Repository`() = runTest {
        // Arrange: Setup the fake repository data
        val dummyHistory = listOf(
            Moderation(
                actionId = "1",
                postId = "post_1",
                moderatorId = "mod_1",
                action = "approve",
                reason = "Good",
                actionAt = kotlinx.datetime.Clock.System.now()
            )
        )
        fakeModerationHistoryFlow.value = dummyHistory

        // Act: Initialize the ViewModel (which triggers the init block collection)
        viewModel = ModViewModel(postRep = mockPostRep, modRep = mockModRep)

        // Assert: Use Turbine to verify the Flow emits the expected collected data
        viewModel.moderationHistory.test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals("approve", result[0].action)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Verifies that loading moderation history for a specific moderator correctly
     * toggles the UI loading state.
     */
    @Test
    fun `loadModerationHistoryFromModUser toggles loading state`() = runTest {
        // Arrange: Initialize ViewModel and mock the repository response
        viewModel = ModViewModel(postRep = mockPostRep, modRep = mockModRep)
        val testModId = "mod_123"

        // Simulate a slight network delay to prevent StateFlow conflation,
        // allowing Turbine to catch the 'true' loading state.
        coEvery { mockModRep.loadModerationHistoryFromModUser(testModId) } coAnswers {
            kotlinx.coroutines.delay(100)
        }

        // Act & Assert: Monitor the loading state flow while triggering the load function
        viewModel.isLoading.test {
            assertEquals(false, awaitItem()) // Verify initial state is false

            viewModel.loadModerationHistoryFromModUser(testModId) // Trigger the action

            assertEquals(true, awaitItem())  // Verify state flips to true during delay
            assertEquals(false, awaitItem()) // Verify state flips back to false after completion
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Verifies that loading moderation history for a specific post correctly
     * toggles the UI loading state.
     */
    @Test
    fun `loadModerationHistoryFromPost toggles loading state`() = runTest {
        // Arrange: Initialize ViewModel and mock the repository response
        viewModel = ModViewModel(postRep = mockPostRep, modRep = mockModRep)
        val testPostId = "post_999"

        // Simulate network delay to prevent StateFlow conflation
        coEvery { mockModRep.getModerationHistoryFromPost(testPostId) } coAnswers {
            kotlinx.coroutines.delay(100)
            fakeModerationHistoryFlow
        }

        // Act & Assert: Monitor the loading state flow while triggering the load function
        viewModel.isLoading.test {
            assertEquals(false, awaitItem()) // Verify initial state is false

            viewModel.loadModerationHistoryFromPost(testPostId) // Trigger the action

            assertEquals(true, awaitItem())  // Verify state flips to true during delay
            assertEquals(false, awaitItem()) // Verify state flips back to false after completion
            cancelAndIgnoreRemainingEvents()
        }
    }
}