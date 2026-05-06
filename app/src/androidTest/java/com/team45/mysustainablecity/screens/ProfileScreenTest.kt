package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.ui.screens.ProfileScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import com.team45.mysustainablecity.viewmodel.ThemeViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.CodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.realtime.Realtime
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.spyk
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the [ProfileScreen].
 *
 * Validates the composition and interaction logic of the profile view:
 * 1. Verifies that user profile data and standard menu items render correctly.
 * 2. Ensures the logout flow executes state callbacks and triggers back-stack navigation.
 *
 * **Architectural Note:**
 * This test utilizes native instances of [PostRep] and [AuthViewModel], alongside native
 * Kotlin objects for Supabase dependencies. This is strictly required to bypass Android
 * Dalvik/Dexmaker limitations (`IncompatibleClassChangeError` when proxying Kotlin interfaces).
 */
class ProfileScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAuthViewModel: AuthViewModel
    private val mockThemeViewModel = mockk<ThemeViewModel>(relaxed = true)

    /**
     * Initializes the test environment before each test case.
     * Mocks the [NavController], [SupabaseClientProvider], and [UserRep],
     * and initializes the [AuthViewModel] with a [PostRep].
     */
    @Before
    fun setup() {
        // 1. Initialize Mocks
        mockNavController = mockk(relaxed = true)

        // 2. Safely initialize Supabase to prevent background crashes
        mockkObject(SupabaseClientProvider)
        every { SupabaseClientProvider.client } returns createSafeTestSupabaseClient()

        // 3. Initialize ViewModels using real instances wrapped in a Spy
        val realPostRep = PostRep()
        realAuthViewModel = spyk(AuthViewModel(postRep = realPostRep))

        // 4. Stub specific View State interactions
        every { realAuthViewModel.getUser() } returns TEST_USERNAME

        // 5. Mock external repository calls
        mockkObject(UserRep)
        coEvery { UserRep.logout() } just Runs
    }

    /**
     * Cleans up all mocks and static mocks after each test case.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    // ---------------------------------------------------------------------------
    // State Rendering Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that the [ProfileScreen] correctly renders the user's data
     * (username and profile picture) and the standard menu items on initial load.
     */
    @Test
    fun profileScreen_initialLoad_rendersUserDataAndMenu() {
        // Arrange
        composeTestRule.setContent {
            ProfileScreen(
                navController = mockNavController,
                authViewModel = realAuthViewModel,
                onLogOut = {},
                themeViewModel = mockThemeViewModel,
            )
        }

        // Assert
        composeTestRule.onNodeWithText(TEST_USERNAME).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(DESC_PROFILE_PICTURE).assertIsDisplayed()
        composeTestRule.onNodeWithText(LABEL_ACCOUNT).assertIsDisplayed()
        composeTestRule.onNodeWithText(LABEL_POSTS).assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------
    // Interaction & Navigation Tests
    // ---------------------------------------------------------------------------

    /**
     * Verifies that clicking the logout button on the [ProfileScreen]
     * correctly triggers the logout flow and navigates the user back to the login screen.
     */
    @Test
    fun profileScreen_clickLogout_navigatesToLogin() {
        // Arrange
        var logOutCallbackTriggered = false

        composeTestRule.setContent {
            ProfileScreen(
                navController = mockNavController,
                authViewModel = realAuthViewModel,
                onLogOut = { logOutCallbackTriggered = true },
                themeViewModel = mockThemeViewModel,
            )
        }

        // Act
        composeTestRule.onNodeWithText(LABEL_LOGOUT)
            .performScrollTo()
            .performClick()

        // Wait for LaunchedEffects and coroutines to finish processing
        composeTestRule.waitForIdle()

        // Assert
        assert(logOutCallbackTriggered) { "The onLogOut callback was not triggered upon clicking Log Out." }
        verify(exactly = 1) {
            mockNavController.navigate(
                route = Screen.Login.route,
                builder = any()
            )
        }
    }

    // ---------------------------------------------------------------------------
    // Private Helpers
    // ---------------------------------------------------------------------------

    /**
     * Constructs a safe, offline Supabase client.
     * Uses native Kotlin objects for internal interfaces to prevent Dexmaker proxy crashes.
     */
    private fun createSafeTestSupabaseClient(): SupabaseClient {
        val mockEngine = MockEngine { respondOk() }

        return createSupabaseClient(
            supabaseUrl = "https://test.supabase.co",
            supabaseKey = "test-api-key"
        ) {
            httpEngine = mockEngine
            install(Auth) {
                sessionManager = object : SessionManager {
                    override suspend fun saveSession(session: UserSession) {}
                    override suspend fun loadSession(): UserSession? = null
                    override suspend fun deleteSession() {}
                }
                codeVerifierCache = object : CodeVerifierCache {
                    override suspend fun saveCodeVerifier(codeVerifier: String) {}
                    override suspend fun loadCodeVerifier(): String? = null
                    override suspend fun deleteCodeVerifier() {}
                }
                autoLoadFromStorage = false
                alwaysAutoRefresh = false
            }
            install(Realtime)
        }
    }

    companion object {
        private const val TEST_USERNAME = "EcoChampion"
        private const val DESC_PROFILE_PICTURE = "Profile picture"
        private const val LABEL_ACCOUNT = "Account"
        private const val LABEL_POSTS = "Posts"
        private const val LABEL_LOGOUT = "Log Out"
    }
}