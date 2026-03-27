package com.team45.mysustainablecity.tests.viewmodel

import android.util.Log
import app.cash.turbine.test
import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.reps.ModRep
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.viewmodel.ModViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ModViewModelTest {

    private lateinit var viewModel: ModViewModel
    private val mockPostRep = mockk<PostRep>(relaxed = true)
    private val fakeModerationHistoryFlow = MutableStateFlow<List<Moderation>>(emptyList())
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Log
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // ModViewModel instantiates ModRep internally
        mockkConstructor(ModRep::class)
        every { anyConstructed<ModRep>().moderationHistory } returns fakeModerationHistoryFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `ViewModel init block automatically collects moderation history from Repository`() = runTest {
        // Arrange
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

        // Act
        viewModel = ModViewModel(postRep = mockPostRep)

        // Assert
        viewModel.moderationHistory.test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals("approve", result[0].action)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadModerationHistoryFromModUser toggles loading state`() = runTest {
        // Arrange
        viewModel = ModViewModel(postRep = mockPostRep)
        val testModId = "mod_123"
        coEvery { anyConstructed<ModRep>().loadModerationHistoryFromModUser(testModId) } returns Unit

        // Act & Assert
        viewModel.isLoading.test {
            assertEquals(false, awaitItem()) // Initial state

            viewModel.loadModerationHistoryFromModUser(testModId)

            assertEquals(true, awaitItem())  // Starts loading
            assertEquals(false, awaitItem()) // Finished loading
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadModerationHistoryFromPost toggles loading state`() = runTest {
        // Arrange
        viewModel = ModViewModel(postRep = mockPostRep)
        val testPostId = "post_999"
        coEvery { anyConstructed<ModRep>().getModerationHistoryFromPost(testPostId) } returns fakeModerationHistoryFlow

        // Act & Assert
        viewModel.isLoading.test {
            assertEquals(false, awaitItem()) // Initial state

            viewModel.loadModerationHistoryFromPost(testPostId)

            assertEquals(true, awaitItem())  // Starts loading
            assertEquals(false, awaitItem()) // Finished loading
            cancelAndIgnoreRemainingEvents()
        }
    }
}
