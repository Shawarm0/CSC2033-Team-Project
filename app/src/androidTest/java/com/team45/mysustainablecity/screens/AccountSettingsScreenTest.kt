package com.team45.mysustainablecity.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.data.classes.User
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import com.team45.mysustainablecity.reps.PostRep
import com.team45.mysustainablecity.reps.UserRep
import com.team45.mysustainablecity.ui.screens.AccountSettingsScreen
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.Clock
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.lang.reflect.Field

/**
 * Instrumented UI tests for the [AccountSettingsScreen].
 *
 * This suite validates the rendering of user profile data and the interaction
 * between the UI and [AuthViewModel]. To bypass specific Dalvik/emulator proxy
 * limitations with Kotlin Flows, this test utilizes Reflection to inject state
 * and a MockEngine to satisfy network dependencies.
 */
class AccountSettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockNavController: NavController
    private lateinit var realAuthViewModel: AuthViewModel

    // Test Data Constants
    private companion object {
        const val FAKE_USER_ID = "123-abc"
        const val FAKE_USERNAME = "EcoChampion"
        const val FAKE_EMAIL = "eco@city.com"
        const val NEW_USERNAME = "GreenHero"
    }

    private val fakeUser = User(
        userID = FAKE_USER_ID,
        username = FAKE_USERNAME,
        email = FAKE_EMAIL,
        role = "user",
        createdAt = Clock.System.now(),
        isActive = true
    )

    /**
     * Initializes the test environment before each test case.
     * Mocks the [NavController], [SupabaseClientProvider], and [UserRep],
     * and initializes the [AuthViewModel].
     */
    @Before
    fun setup() {
        mockNavController = mockk(relaxed = true)

        // Setup Mock Supabase Client to prevent actual network calls[cite: 1]
        mockkObject(SupabaseClientProvider)
        val dummyClient = createSupabaseClient("https://test.supabase.co", "key") {
            httpEngine = MockEngine { respondOk() }
            install(Auth)
        }
        every { SupabaseClientProvider.client } returns dummyClient

        // Mock UserRep static methods for update logic
        mockkObject(UserRep)
        coEvery { UserRep.setUsername(any()) } returns true
        coEvery { UserRep.updateEmail(any()) } returns true

        // Instantiate REAL objects to avoid proxy generation crashes
        val realPostRep = PostRep()
        realAuthViewModel = AuthViewModel(postRep = realPostRep)
    }

    /**
     * Cleans up all mocks and static mocks after each test case.
     */
    @After
    fun tearDown() {
        unmockkAll()
    }

    // --- Helper Methods ---

    /**
     * Renders the AccountSettingsScreen and forces state injection.
     * Injection is performed twice to ensure it wins the race against
     * the ViewModel's internal init/collection coroutines.
     */
    private fun renderScreenWithState() {
        injectState(realAuthViewModel, "_authState", fakeUser)
        composeTestRule.setContent {
            AccountSettingsScreen(mockNavController, realAuthViewModel)
        }
        // Secondary injection to ensure UI consistency[cite: 2]
        injectState(realAuthViewModel, "_authState", fakeUser)
        composeTestRule.waitForIdle()
    }

    /**
     * Injects a value into a private field of the ViewModel using Reflection.
     * This bypasses MockK's Flow-proxying limitations on Android emulators.
     */
    private fun injectState(viewModel: AuthViewModel, fieldName: String, value: Any?) {
        val field: Field = viewModel.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(viewModel) as MutableStateFlow<User?>
        stateFlow.value = value as User?
    }

    // --- Test Cases ---

    /**
     * Verifies that the [AccountSettingsScreen] correctly renders user information
     * retrieved from the [AuthViewModel].
     */
    @Test
    fun accountSettings_rendersUserInformation_fromViewModel() {
        // Act
        renderScreenWithState()

        // Assert
        composeTestRule.onNodeWithText(FAKE_USERNAME, substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(FAKE_EMAIL, substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    /**
     * Verifies that the "Save Changes" button is disabled when no modifications
     * have been made to the user's profile information.
     */
    @Test
    fun accountSettings_saveButtonDisabled_whenNoChangesPresent() {
        // Act
        renderScreenWithState()

        // Assert
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    }

    /**
     * Verifies that modifying the username enables the "Save Changes" button
     * and that clicking it correctly triggers the repository update logic.
     */
    @Test
    fun accountSettings_modifyingUsername_enablesSaveAndTriggersRepository() {
        // Arrange
        renderScreenWithState()

        // Act: Target the Username CustomTextField (index 0)
        val usernameField = composeTestRule.onAllNodes(hasSetTextAction())[0]
        usernameField.performTextReplacement(NEW_USERNAME)

        // Assert: Button should enable
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        // Act: Perform Save
        composeTestRule.onNodeWithText("Save Changes").performClick()

        // Assert: Verify ViewModel requested Repository update[cite: 2]
        coVerify(exactly = 1) { UserRep.setUsername(NEW_USERNAME) }
    }

    /**
     * Verifies that clicking the "Change Password" button correctly navigates
     * the user to the [Screen.ChangePassword] route.
     */
    @Test
    fun accountSettings_clickingChangePassword_navigatesToCorrectRoute() {
        // Arrange
        renderScreenWithState()

        // Act
        composeTestRule.onNodeWithText("Change Password").performClick()

        // Assert
        verify(exactly = 1) { mockNavController.navigate(Screen.ChangePassword.route) }
    }
}