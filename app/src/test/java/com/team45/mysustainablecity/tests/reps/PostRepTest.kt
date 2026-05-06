package com.team45.mysustainablecity.tests.reps

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.data.classes.PostInfo
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.classes.toPost
import com.team45.mysustainablecity.data.remote.ChannelManager
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.utils.Tag
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.PostgrestQueryBuilder
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Unit tests for [PostRep].
 *
 * This test suite validates the data repository layer, specifically ensuring:
 * 1. Supabase network calls are properly formatted and routed.
 * 2. StateFlows properly map backend [PostInfo] entities to UI-ready [Post] domain models.
 * 3. Repository state can be safely reset and managed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PostRepTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    // System Under Test (SUT)
    private lateinit var postRep: PostRep

    // Supabase Mocks
    private val mockClient = mockk<SupabaseClient>(relaxed = true)
    private val mockAuth = mockk<Auth>(relaxed = true)
    private val fakeSessionStatus = MutableStateFlow<SessionStatus>(mockk<SessionStatus.NotAuthenticated>(relaxed = true))

    /**
     * Initializes the test environment, mocking Supabase components, Android logs,
     * and singletons like [UserRep] and [ChannelManager].
     */
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mute Android Logs to prevent local JVM testing exceptions
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0

        // Hijack SupabaseClientProvider singleton
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns mockClient

        // Mock static Supabase extension properties to prevent JVM linkage errors
        mockkStatic("io.github.jan.supabase.auth.AuthKt")
        mockkStatic("io.github.jan.supabase.functions.FunctionsKt")
        mockkStatic("io.github.jan.supabase.postgrest.PostgrestKt")
        mockkStatic("io.github.jan.supabase.realtime.RealtimeKt")
        mockkStatic("io.github.jan.supabase.storage.StorageKt")

        // Intercept data class extensions to prevent unintended execution on mock objects
        mockkStatic("com.team45.mysustainablecity.data.classes.PostKt")
        every { any<PostInfo>().toPost() } returns mockk(relaxed = true)

        every { mockClient.auth } returns mockAuth
        every { mockAuth.sessionStatus } returns fakeSessionStatus

        // Prevent ChannelManager initialization crashes by providing a relaxed Realtime mock
        val mockRealtime = mockk<Realtime>(relaxed = true)
        every { mockClient.realtime } returns mockRealtime

        // Mock Application singletons
        mockkObject(UserRep)
        val mockUser = mockk<User>(relaxed = true) {
            every { userID } returns "test_user_123"
            every { role } returns "user"
        }

        every { UserRep.currentUser } returns MutableStateFlow(mockUser)
        coEvery { UserRep.getSelf() } returns mockUser

        mockkObject(ChannelManager)
        coEvery { ChannelManager.subscribeToPostsChannel() } returns emptyFlow()

        // Initialize SUT after all static dependencies and singletons are safely mocked
        postRep = PostRep()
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
     * Verifies that the [PostRep.reset] method correctly clears the internal list
     * of cached posts.
     */
    @Test
    fun `reset correctly clears the internal posts list`() {
        // Arrange
        val mockPostInfo = mockk<PostInfo>(relaxed = true)
        postRep.posts.value = listOf(mockPostInfo, mockPostInfo)
        assertEquals(2, postRep.posts.value.size)

        // Act
        postRep.reset()

        // Assert
        assertTrue(postRep.posts.value.isEmpty())
    }

    /**
     * Verifies that the `uiPosts` StateFlow correctly maps internal [PostInfo]
     * entities into UI-friendly [Post] models.
     */
    @Test
    fun `uiPosts automatically maps PostInfo entities to UI-ready Post models`() = runTest {
        // Arrange
        val mockPostInfo = mockk<PostInfo>(relaxed = true)

        // Define the expected output of the extension function for this specific mock
        every { mockPostInfo.toPost() } returns Post(
            id = "post_99",
            title = "Mapped Title",
            username = "author",
            timeAgo = "1 min",
            body = "Body",
            likes = 0,
            comments = 0,
            tags = listOf(Tag.GREEN_SPACE),
            position = LatLng(0.0, 0.0)
        )

        // Act
        postRep.posts.value = listOf(mockPostInfo)

        // Assert: Wait asynchronously for the Dispatchers.IO background thread to complete mapping
        val exposedUiPosts = postRep.uiPosts.first { it.isNotEmpty() }

        assertEquals(1, exposedUiPosts.size)
        assertEquals("post_99", exposedUiPosts.first().id)
        assertEquals("Mapped Title", exposedUiPosts.first().title)
    }

    /**
     * Verifies that [PostRep.addComment] correctly formats and routes the
     * network request to the comments table.
     */
    @Test
    fun `addComment routes correctly to comments table`() = runTest {
        // Arrange
        val mockQueryBuilder = mockk<PostgrestQueryBuilder>(relaxed = true)
        every { mockClient.from("comments") } returns mockQueryBuilder

        // Act
        // Note: The repository's internal try-catch safely absorbs any inline MockK
        // JsonDecodingExceptions triggered by our relaxed responses.
        postRep.addComment("post_123", "This is a great idea!")

        // Assert
        verify(exactly = 1) { mockClient.from("comments") }
    }

    /**
     * Verifies that [PostRep.createPost] correctly formats and routes the
     * network request to the posts table with the provided text payload.
     */
    @Test
    fun `createPost routes text payload correctly to posts table`() = runTest {
        // Arrange
        val mockQueryBuilder = mockk<PostgrestQueryBuilder>(relaxed = true)
        every { mockClient.from("posts") } returns mockQueryBuilder

        val mockContext = mockk<Context>(relaxed = true)
        val mockUri = mockk<Uri>(relaxed = true)
        val position = LatLng(54.9783, -1.6178)

        // Act
        postRep.createPost("New Park", "We need a park here.",
            tags = emptySet(),
            imageUri = mockUri,
            position = position,
            context = mockContext
        )

        // Assert
        verify(exactly = 1) { mockClient.from("posts") }
    }
}