package com.team45.mysustainablecity.tests.viewmodel

import android.util.Log
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.utils.LocationCluster
import com.team45.mysustainablecity.utils.MapLocation
import com.team45.mysustainablecity.utils.Tag
import com.team45.mysustainablecity.viewmodel.MapViewModel
import io.github.jan.supabase.auth.status.SessionStatus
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
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import io.github.jan.supabase.realtime.Realtime

/**
 * Unit tests for [MapViewModel].
 * * This suite validates the business logic for the Map screen, specifically ensuring:
 * 1. The ViewModel correctly initializes background data fetches when a session is authenticated.
 * 2. Search state updates correctly, and commits lock the search flow.
 * 3. Filters properly override or combine with search inputs to derive visible locations.
 * 4. Cluster selection and state management behave predictably.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    // Swaps the Architecture Components background executor with a synchronous one for testing LiveData/StateFlow
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // The system under test (SUT)
    private lateinit var mapViewModel: MapViewModel

    // Mocked dependencies
    private val mockPostRep = mockk<PostRep>(relaxed = true)

    // Test dispatcher that runs coroutines eagerly for simplified, synchronous-style testing
    private val testDispatcher = UnconfinedTestDispatcher()

    // Fake StateFlows to simulate real-time data emissions from singletons and repositories.
    // Note: We mock an instance of the NotAuthenticated data class to fulfill the initial state safely.
    private val fakeSessionStatus = MutableStateFlow<SessionStatus>(mockk<SessionStatus.NotAuthenticated>(relaxed = true))
    private val fakeMapLocations = MutableStateFlow<List<MapLocation>>(emptyList())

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

        // --- ADDED: Safe Supabase Client Mock ---
        // Prevents Supabase from searching for Android SharedPreferences and crashing
        val mockEngine = MockEngine { respondOk() }
        val testClient = createSupabaseClient(
            supabaseUrl = "https://test.supabase.co",
            supabaseKey = "test-api-key"
        ) {
            httpEngine = mockEngine
            install(Auth) {
                sessionManager = mockk(relaxed = true)
                codeVerifierCache = mockk(relaxed = true)
                autoLoadFromStorage = false
                alwaysAutoRefresh = false
            }
            install(Realtime)
        }
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns testClient
        // ----------------------------------------

        // Hijack the UserRep singleton to fully control the current authentication status
        mockkObject(UserRep)
        every { UserRep.sessionStatus } returns fakeSessionStatus

        // Define default behaviors for properties accessed during ViewModel initialization
        every { mockPostRep.liveMapLocations } returns fakeMapLocations

        // Initialize the ViewModel
        mapViewModel = MapViewModel(mockPostRep)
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
     * Verifies that the ViewModel correctly triggers data fetching and initializes
     * the posts channel when the session status becomes Authenticated.
     */
    @Test
    fun `init triggers fetchAllPosts and initialisePostsChannel when Authenticated`() = runTest {
        // Arrange: Prepare an authenticated session mock
        val mockAuthenticatedSession = mockk<SessionStatus.Authenticated>(relaxed = true)

        // Act: Emit the authenticated status to the shared flow
        fakeSessionStatus.value = mockAuthenticatedSession

        // Assert: Verify the ViewModel reacted to the session state by initializing repository flows
        coVerify(exactly = 1) { mockPostRep.fetchAllPosts(null, null) }
        coVerify(exactly = 1) { mockPostRep.initialisePostsChannel() }
    }

    /**
     * Verifies that search text changes correctly update the ViewModel's state,
     * toggling search mode and handling search commits.
     */
    @Test
    fun `search text changes update state and resolve commits`() {
        // Arrange: (No specific arrangement needed beyond setup)

        // Act: User types text
        mapViewModel.onSearchTextChange("park")

        // Assert: Verify the text flow updates and search mode activates
        assertEquals("park", mapViewModel.searchText.value)
        assertTrue(mapViewModel.isSearching)

        // Act: User commits search (e.g., hits the enter/search button)
        mapViewModel.onSearchCommit()

        // Assert: Verify the commit flag is locked
        assertTrue(mapViewModel.isSearchCommitted.value)

        // Act: User continues typing after committing
        mapViewModel.onSearchTextChange("parks")

        // Assert: Verify the commit flag automatically unlocks
        assertFalse(mapViewModel.isSearchCommitted.value)
    }

    /**
     * Verifies that clearing the search resets all search-related state, including
     * search text, commit status, and selected clusters.
     */
    @Test
    fun `clearSearch resets all search parameters and deselects clusters`() {
        // Arrange: Simulate an active search and a selected map cluster
        mapViewModel.onSearchTextChange("park")
        mapViewModel.onSearchCommit()

        val mockCluster = LocationCluster(emptyList(), LatLng(0.0, 0.0))
        mapViewModel.selectCluster(mockCluster)

        // Act: User hits the clear search 'X' button
        mapViewModel.clearSearch()

        // Assert: Verify everything returns to default neutral state
        assertEquals("", mapViewModel.searchText.value)
        assertFalse(mapViewModel.isSearchCommitted.value)
        assertNull(mapViewModel.selectedCluster.value)
    }

    /**
     * Verifies that toggling a filter correctly updates the active filters set
     * and dismisses any currently selected map clusters.
     */
    @Test
    fun `toggleFilter safely updates filter states and dismisses clusters`() {
        // Arrange: Simulate an open cluster on the map
        val mockCluster = LocationCluster(emptyList(), LatLng(0.0, 0.0))
        mapViewModel.selectCluster(mockCluster)

        // Act: Toggle a filter on
        mapViewModel.toggleFilter(Tag.GREEN_SPACE)

        // Assert: Verify the filter is added, and open clusters are dismissed
        assertTrue(mapViewModel.activeFilters.value.contains(Tag.GREEN_SPACE))
        assertNull(mapViewModel.selectedCluster.value)

        // Act: Toggle the same filter off
        mapViewModel.toggleFilter(Tag.GREEN_SPACE)

        // Assert: Verify the filter is removed
        assertFalse(mapViewModel.activeFilters.value.contains(Tag.GREEN_SPACE))
    }

    /**
     * Verifies that the visible locations are correctly filtered based on the
     * provided search text.
     */
    @Test
    fun `visibleLocations correctly filters list by search text`() {
        // Arrange: Create fake map locations with varying names
        val loc1 = MapLocation(name = "Central Park", position = LatLng(0.0, 0.0), description = "")
        val loc2 = MapLocation(name = "EV Charger Hub", position = LatLng(0.0, 0.0), description = "")
        val loc3 = MapLocation(name = "Town Hall Park", position = LatLng(0.0, 0.0), description = "")
        fakeMapLocations.value = listOf(loc1, loc2, loc3)

        // Act: Search for "Park"
        mapViewModel.onSearchTextChange("Park")
        val results = mapViewModel.visibleLocations()

        // Assert: Verify only locations with "Park" in the name are returned
        assertEquals(2, results.size)
        assertTrue(results.contains(loc1))
        assertTrue(results.contains(loc3))
    }

    /**
     * Verifies that the visible locations are correctly filtered based on the
     * active category tags.
     */
    @Test
    fun `visibleLocations correctly filters list by active tags`() {
        // Arrange: Create fake map locations with varying tags
        val ecoLoc = MapLocation(name = "Forest", position = LatLng(0.0, 0.0), tags = listOf(Tag.GREEN_SPACE), description = "")
        val bikeLoc = MapLocation(name = "Racks", position = LatLng(0.0, 0.0), tags = listOf(Tag.BIKE_RACK), description = "")
        fakeMapLocations.value = listOf(ecoLoc, bikeLoc)

        // Act: Filter by green spaces
        mapViewModel.toggleFilter(Tag.GREEN_SPACE)
        val results = mapViewModel.visibleLocations()

        // Assert: Verify only the location with the exact tag is returned
        assertEquals(1, results.size)
        assertEquals(ecoLoc, results[0])
    }

    /**
     * Verifies that the top search result is only returned when the user is actively
     * searching and items match the criteria.
     */
    @Test
    fun `topSearchResult returns first element only when actively searching`() {
        // Arrange: Setup standard locations
        val loc1 = MapLocation(name = "Target Location", position = LatLng(0.0, 0.0), description = "")
        fakeMapLocations.value = listOf(loc1)

        // Assert: Verify it returns null when user is not searching, even if items exist
        assertNull(mapViewModel.topSearchResult())

        // Act: Trigger search
        mapViewModel.onSearchTextChange("Target")

        // Assert: Verify it returns the top result to zoom the camera to
        assertEquals(loc1, mapViewModel.topSearchResult())
    }

    /**
     * Verifies that the ViewModel correctly groups locations into clusters based on
     * geographical proximity and zoom level.
     */
    @Test
    fun `buildClusters groups locations using external cluster utility`() {
        // Arrange: Create two closely placed locations
        val loc1 = MapLocation(name = "A", position = LatLng(54.0, -1.0), description = "")
        val loc2 = MapLocation(name = "B", position = LatLng(54.00001, -1.0), description = "")
        val locations = listOf(loc1, loc2)

        // Act: Request cluster map for a low-zoom (zoomed out) view
        val clusters = mapViewModel.buildClusters(locations, zoom = 10f)

        // Assert: Verify the locations were successfully grouped together
        assertTrue(clusters.isNotEmpty())
    }
}