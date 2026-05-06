package com.team45.mysustainablecity.tests.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import app.cash.turbine.test
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import io.mockk.*
import junit.framework.TestCase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Unit tests for [DiscoverViewModel].
 * * This suite validates the business logic for the Discover feed, specifically ensuring:
 * 1. Posts are correctly filtered based on active tag selections.
 * 2. Optimistic UI updates for liking and unliking posts calculate totals accurately.
 * 3. The ViewModel correctly delegates post creation and commenting to the repository.
 * 4. Moderation actions strictly enforce user role authorization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelTest {

    // Swaps the Architecture Components background executor with a synchronous one for testing LiveData/StateFlow
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // The system under test (SUT)
    private lateinit var discoverViewModel: DiscoverViewModel

    // Mocked dependencies
    private val mockPostRep = mockk<PostRep>(relaxed = true)

    // Test dispatcher that runs coroutines eagerly for simplified, synchronous-style testing
    private val testDispatcher = UnconfinedTestDispatcher()

    // Fake StateFlows to simulate real-time data emissions from the PostRep
    private val fakeUiPostsFlow = MutableStateFlow<List<Post>>(emptyList())

    /**
     * Prepares the isolated test environment before each test runs.
     * Intercepts Android-specific dependencies and hijacks singletons to control data flow.
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Log to prevent UnsatisfiedLinkError crashes in the local JVM
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        // Hijack the UserRep singleton to fully control the current logged-in user state
        mockkObject(UserRep)
        every { UserRep.currentUser } returns MutableStateFlow(null)

        // Define default behaviors for properties accessed during ViewModel initialization
        every { mockPostRep.uiPosts } returns fakeUiPostsFlow
        // Mock the internal `posts` flow to prevent crashes when the ViewModel mutates local state
        every { mockPostRep.posts } returns MutableStateFlow(emptyList())

        // Initialize the ViewModel
        discoverViewModel = DiscoverViewModel(mockPostRep)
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
     * Verifies that [DiscoverViewModel.toggleFilter] correctly adds and removes
     * tags from the active filters set.
     */
    @Test
    fun `toggleFilter updates activeFilters state`() = runTest {
        // Arrange: (No specific arrangement needed beyond setup)

        // Act: Toggle a filter on
        discoverViewModel.toggleFilter(Tag.GREEN_SPACE)

        // Assert: Verify the filter is added to the active set
        assertTrue(discoverViewModel.activeFilters.value.contains(Tag.GREEN_SPACE))

        // Act: Toggle the same filter off
        discoverViewModel.toggleFilter(Tag.GREEN_SPACE)

        // Assert: Verify the filter is removed from the active set
        assertFalse(discoverViewModel.activeFilters.value.contains(Tag.GREEN_SPACE))
    }

    /**
     * Verifies that [DiscoverViewModel.visiblePosts] correctly filters the feed
     * based on the currently active tags.
     */
    @Test
    fun `visiblePosts correctly filters posts based on active tags`() = runTest {
        // Arrange: Generate fake posts with specific tags
        val ecoPost = mockk<Post>(relaxed = true) {
            every { id } returns "1"
            every { tags } returns listOf(Tag.GREEN_SPACE)
        }
        val transportPost = mockk<Post>(relaxed = true) {
            every { id } returns "2"
            every { tags } returns listOf(Tag.BIKE_RACK)
        }

        // Push these posts into the fake repository flow BEFORE testing the filter
        fakeUiPostsFlow.value = listOf(ecoPost, transportPost)

        // Act: Apply the GREEN_SPACE filter
        discoverViewModel.toggleFilter(Tag.GREEN_SPACE)

        // Assert: Use Turbine to verify the derived StateFlow correctly filters the items
        discoverViewModel.visiblePosts.test {
            val visible = awaitItem()
            assertEquals(1, visible.size)
            assertEquals("1", visible.first().id)
            cancelAndIgnoreRemainingEvents() // Required to prevent Turbine from deadlocking
        }
    }

    /**
     * Verifies that liking and unliking a post via the ViewModel correctly
     * performs optimistic UI updates to the like count and state.
     */
    @Test
    fun `toggleLike correctly adjusts local like count and liked state`() {
        // Arrange: Create a mock post with a starting like count of 10
        val postId = "post_123"
        val mockPost = mockk<Post>(relaxed = true) {
            every { id } returns postId
            every { likes } returns 10
        }

        // Act: Toggle like ON
        discoverViewModel.toggleLike(postId)

        // Assert: Verify the adjustment map adds 1, and total count becomes 11
        assertEquals(true, discoverViewModel.likedPosts.value[postId])
        assertEquals(11, discoverViewModel.getLikeCount(mockPost))

        // Act: Toggle like OFF
        discoverViewModel.toggleLike(postId)

        // Assert: Verify the adjustment map subtracts 1, and total count reverts to 10
        assertEquals(false, discoverViewModel.likedPosts.value[postId])
        assertEquals(10, discoverViewModel.getLikeCount(mockPost))
    }

    /**
     * Verifies that adding a comment through the ViewModel correctly delegates
     * the operation to the [PostRep].
     */
    @Test
    fun `addComment delegates directly to PostRep`() = runTest {
        // Arrange: Define comment parameters
        val postId = "post_123"
        val commentContent = "This is a great idea!"

        // Act: Trigger the ViewModel method
        discoverViewModel.addComment(postId, commentContent)

        // Assert: Verify the ViewModel passed the exact parameters to the repository
        coVerify(exactly = 1) { mockPostRep.addComment(postId, commentContent) }
    }

    /**
     * Verifies that creating a new post through the ViewModel correctly delegates
     * the operation and its parameters to the [PostRep].
     */
    @Test
    fun `createPost delegates directly to PostRep`() = runTest {
        // Arrange: Define post parameters
        val title = "New Park"
        val body = "We need a park here."
        val mockUri = mockk<Uri>()
        val location = LatLng(54.9783, -1.6178)
        val mockContext = mockk<Context>()

        // Act: Trigger the ViewModel method
        discoverViewModel.createPost(
            title, body, mockUri, location, mockContext,
            tags = emptySet()
        )

        // Assert: Verify the ViewModel passed the exact parameters to the repository
        coVerify(exactly = 1) { mockPostRep.createPost(
            title, body, mockUri, location, mockContext,
            tags = emptySet()
        ) }
    }

    /**
     * Verifies that a moderator user can successfully approve a post and that
     * the correct repository call is made.
     */
    @Test
    fun `approvePost invokes updatePostStatus when user is a moderator`() = runTest {
        // Arrange: Mock the current session as a valid moderator
        val modUser = mockk<User>(relaxed = true) {
            every { userID } returns "mod_99"
            every { role } returns "mod"
        }
        every { UserRep.currentUser } returns MutableStateFlow(modUser)
        val postId = "post_approve_me"

        // Act: Attempt to approve the post
        discoverViewModel.approvePost(postId)

        // Assert: Verify the repository was called with the "approved" status and correct Moderation details
        coVerify(exactly = 1) {
            mockPostRep.updatePostStatus(
                eq(postId),
                eq("approved"),
                match { it.action == "approve" && it.moderatorId == "mod_99" }
            )
        }
    }

    /**
     * Verifies that a non-moderator user is prevented from approving posts,
     * ensuring proper authorization checks are in place.
     */
    @Test
    fun `approvePost logs error and aborts when user is not a moderator`() = runTest {
        // Arrange: Mock the current session as a standard user
        val standardUser = mockk<User>(relaxed = true) {
            every { userID } returns "user_1"
            every { role } returns "user"
        }
        every { UserRep.currentUser } returns MutableStateFlow(standardUser)
        val postId = "post_approve_me"

        // Act: Attempt to approve the post
        discoverViewModel.approvePost(postId)

        // Assert: Verify the repository method was NOT called due to lack of authorization
        coVerify(exactly = 0) { mockPostRep.updatePostStatus(any(), any(), any()) }

        // Assert: Verify the authorization error was logged appropriately
        verify { Log.e("DiscoverViewModel", match { it.contains("User is not a moderator") }) }
    }

    /**
     * Verifies that a moderator user can successfully reject a post and that
     * the correct repository call is made.
     */
    @Test
    fun `rejectPost invokes updatePostStatus when user is a moderator`() = runTest {
        // Arrange: Mock the current session as a valid moderator
        val modUser = mockk<User>(relaxed = true) {
            every { userID } returns "mod_99"
            every { role } returns "mod"
        }
        every { UserRep.currentUser } returns MutableStateFlow(modUser)
        val postId = "post_reject_me"

        // Act: Attempt to reject the post
        discoverViewModel.rejectPost(postId)

        // Assert: Verify the repository was called with the "rejected" status and correct Moderation details
        coVerify(exactly = 1) {
            mockPostRep.updatePostStatus(
                eq(postId),
                eq("rejected"),
                match { it.action == "reject" }
            )
        }
    }
}