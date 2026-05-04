package com.team45.mysustainablecity

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.team45.mysustainablecity.ui.components.BottomBar
import com.team45.mysustainablecity.ui.components.LocationPickerScreen
import com.team45.mysustainablecity.ui.screens.AccountSettingsScreen
import com.team45.mysustainablecity.ui.screens.AlertsScreen
import com.team45.mysustainablecity.ui.screens.ChangePasswordScreen
import com.team45.mysustainablecity.ui.screens.CreatePostScreen
import com.team45.mysustainablecity.ui.screens.DiscoverScreen
import com.team45.mysustainablecity.ui.screens.HomeScreen
import com.team45.mysustainablecity.ui.screens.LoginScreen
import com.team45.mysustainablecity.ui.screens.EditPostScreen
import com.team45.mysustainablecity.ui.screens.MyPostsScreen
import com.team45.mysustainablecity.ui.screens.PostScreen
import com.team45.mysustainablecity.ui.screens.SignUpScreen
//import com.team45.mysustainablecity.ui.theme.Background
import com.team45.mysustainablecity.ui.theme.MySustainableCityTheme
import com.team45.mysustainablecity.utils.AppContainer
import com.team45.mysustainablecity.viewmodel.AlertsViewModel
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import com.team45.mysustainablecity.viewmodel.DiscoverViewModel
import com.team45.mysustainablecity.viewmodel.MapViewModel
import com.team45.mysustainablecity.viewmodel.ModViewModel
import com.team45.mysustainablecity.viewmodel.AppTheme
import com.team45.mysustainablecity.viewmodel.ThemeViewModel
import com.google.maps.android.compose.ComposeMapColorScheme

/**
 * The main entry point of the app
 */
class MainActivity : ComponentActivity() {

    val appContainer = AppContainer()
    //val authViewModel = AuthViewModel(userRep = appContainer.userRepository)
    val authViewModel = AuthViewModel(postRep = appContainer.postRepository)
    val mapViewModel = MapViewModel(postRep = appContainer.postRepository)
    val discoverViewModel = DiscoverViewModel(postRep = appContainer.postRepository)
    val alertsViewModel = AlertsViewModel()



    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val themeViewModel = ThemeViewModel(prefs)


        splashScreen.setKeepOnScreenCondition {
            !authViewModel.isSessionReady.value
        }


        enableEdgeToEdge()

        setContent {
            MySustainableCityTheme {
                val rootNavController = rememberNavController()
                AppNavigation(
                    rootNavController,
                    authViewModel,
                    mapViewModel,
                    discoverViewModel,
                    alertsViewModel,
                    themeViewModel
                )
            }
        }
    }

    /**
     * Called when the activity is becoming visible to the user.
     * This is followed by [onResume] if the activity comes to the foreground.
     */
    override fun onStart() {
        super.onStart()
    }

    /**
     * Called when the activity starts interacting with the user.
     * This is a good place to start animations or resume resources.
     */
    override fun onResume() {
        super.onResume()
        Log.d("MainActivity", "onResume() called")
    }

    /**
     * Called when the system is about to put the activity into the background.
     * Use this to pause animations or save UI-related data.
     */
    override fun onPause() {
        super.onPause()
        Log.d("MainActivity", "onPause() called")
    }

    /**
     * Called when the activity is no longer visible to the user.
     * Stop any processes that shouldn't run in the background here.
     */
    override fun onStop() {
        super.onStop()
        Log.d("MainActivity", "onStop() called")

    }

    /**
     * Called before the activity is destroyed.
     * Use this for final cleanup like releasing resources.
     */
    override fun onDestroy() {
        super.onDestroy()
        Log.d("MainActivity", "onDestroy() called")

    }

    /**
     * Called after the activity has been stopped and is restarting again.
     * This is followed by [onStart].
     */
    override fun onRestart() {
        super.onRestart()
        Log.d("MainActivity", "onRestart() called")
    }
}

/**
 * Represents all the screens/routes used in the application.
 *
 * Each screen is defined as a sealed object with,
 * - [route] a unique string,
 * - [filledIcon] which is the icon when selected.
 * - [outlinedIcon] which is the icon when not selected.
 */
sealed class Screen(
    val route: String,
    val filledIcon: ImageVector? = null,
    val outlinedIcon: ImageVector? = null
) {
    object Home : Screen("home", Icons.Filled.Place, Icons.Outlined.Place)
    object Discover : Screen("discover", Icons.Filled.Explore, Icons.Outlined.Explore)
    object Alerts : Screen ("alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications)
    object Post : Screen("post")
    object DiscoverPost : Screen("discover?locationName={locationName}") {
        fun createRoute(locationName: String) = "discover?locationName=$locationName"
    }
    object LocationPicker : Screen("location_picker")
    object CreatePost : Screen("create_post")
    object Login : Screen("login")
    object SignUp : Screen("signup")
    object Profile : Screen("profile")
    object AccountSettings : Screen("account_settings")
    object ChangePassword : Screen("change_password")
    object MyPosts : Screen("my_posts")
    object EditPost : Screen("edit_post?postId={postId}") {
        fun createRoute(postId: String) = "edit_post?postId=$postId"
    }
}


@Composable
fun AppNavigation(
    rootNavController: NavHostController,
    authViewModel: AuthViewModel,
    mapViewModel: MapViewModel,
    discoverViewModel: DiscoverViewModel,
    alertsViewModel: AlertsViewModel,
    themeViewModel: ThemeViewModel
) {
    val isAuthenticated by authViewModel.isAuthenticated.collectAsState()
    val isSessionReady by authViewModel.isSessionReady.collectAsState()

    if (!isSessionReady) return

    // Remember the start destination so NavHost doesn't get recreated on auth change
    val startDestination = remember {
        if (isAuthenticated) Screen.Home.route else Screen.Login.route
    }


    NavHost(
        navController = rootNavController,
        startDestination = startDestination,
        enterTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route

            when (from) {

                // Logout: Main → Login
                Screen.Discover.route,
                Screen.Home.route,
                Screen.Alerts.route,
                Screen.Profile.route -> {
                    if (to == Screen.Login.route) {
                        fadeIn(
                            animationSpec = tween(1000)
                        )
                    } else EnterTransition.None
                }

                // Forward: Login → SignUp or Main
                Screen.Login.route if to in listOf(
                    Screen.SignUp.route,
                    Screen.Home.route,
                    Screen.Discover.route,
                    Screen.Alerts.route
                ) -> {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(300)
                    )
                }

                Screen.SignUp.route if to == Screen.Login.route -> {
                    EnterTransition.None
                }

                else -> EnterTransition.None
            }
        },

        exitTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route

            when (// Forward: Login → SignUp or Main
                from) {
                Screen.Login.route if to in listOf(
                    Screen.SignUp.route,
                    Screen.Home.route,
                    Screen.Discover.route,
                    Screen.Alerts.route
                ) -> {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(300)
                    )
                }

                // Back: SignUp → Login
                Screen.SignUp.route if to == Screen.Login.route -> {
                    slideOutHorizontally(
                        targetOffsetX = { it },   // 👉 move SignUp to right
                        animationSpec = tween(300)
                    )
                }

                else -> ExitTransition.None
            }
        }
    ) {
        composable(Screen.Login.route) { LoginScreen(rootNavController, authViewModel) }
        composable(Screen.SignUp.route) { SignUpScreen(rootNavController, authViewModel) }
        composable(Screen.Home.route) { MainScaffold(authViewModel, rootNavController, mapViewModel, discoverViewModel, alertsViewModel, themeViewModel) }
    }

}





@Composable
fun MainScaffold(
    authViewModel: AuthViewModel,
    rootNavController: NavHostController,
    mapViewModel: MapViewModel,
    discoverViewModel: DiscoverViewModel,
    alertsViewModel: AlertsViewModel,
    themeViewModel: ThemeViewModel
) {
    val innerNavController = rememberNavController()
    val currentBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    val userLocation by mapViewModel.userLocation.collectAsState()
    val mapColorScheme = when (themeViewModel.currentTheme) {
        AppTheme.DARK, AppTheme.MIDNIGHT, AppTheme.EMBER -> ComposeMapColorScheme.DARK
        else -> ComposeMapColorScheme.LIGHT
    }

    Scaffold(
        //containerColor = Background,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in listOf(
                    Screen.Home.route,
                    Screen.Discover.route,
                    Screen.Alerts.route
                )
            ) {
                BottomBar(
                    selectedScreen = currentRoute ?: Screen.Home.route,
                    onScreenSelected = { screen ->
                        // Prevent recomposition on clicking the same screen
                        if (currentRoute != screen.route) {
                            innerNavController.navigate(screen.route) {
                                popUpTo(innerNavController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->

        NavHost(
            navController = innerNavController,
            startDestination = Screen.Home.route,
            enterTransition = {
                val to = targetState.destination.route
                when {
                    to == Screen.DiscoverPost.route || to == Screen.CreatePost.route || to == Screen.LocationPicker.route ->
                        slideInVertically(initialOffsetY = { it }, animationSpec = tween(500))
                    to == Screen.AccountSettings.route || to == Screen.ChangePassword.route || to == Screen.MyPosts.route ->
                        slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300))
                    to == Screen.EditPost.route ->
                        slideInVertically(initialOffsetY = { it }, animationSpec = tween(500))
                    else -> EnterTransition.None
                }
            },
            exitTransition = {
                val from = initialState.destination.route
                when {
                    from == Screen.DiscoverPost.route || from == Screen.CreatePost.route || from == Screen.LocationPicker.route ->
                        slideOutVertically(targetOffsetY = { it }, animationSpec = tween(500))
                    from == Screen.AccountSettings.route || from == Screen.ChangePassword.route || from == Screen.MyPosts.route ->
                        slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300))
                    from == Screen.EditPost.route ->
                        slideOutVertically(targetOffsetY = { it }, animationSpec = tween(500))
                    else ->
                    ExitTransition.None
                }
            }

        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    innerNavController,
                    rootNavController,
                    padding,
                    authViewModel,
                    mapViewModel,
                    themeViewModel
                )
            }
            composable(Screen.Discover.route) {
                DiscoverScreen(
                    padding,
                    innerNavController,
                    discoverViewModel
                )
            }
            composable(
                route = Screen.DiscoverPost.route,
                arguments = listOf(navArgument("locationName") { nullable = true })
            ) { backStackEntry ->
                val postID = backStackEntry.arguments?.getString("locationName")
                PostScreen(discoverViewModel, mapViewModel, innerNavController, postID, padding)
            }
            composable(Screen.Alerts.route) {
                AlertsScreen(innerNavController, padding, alertsViewModel)
            }
            composable(Screen.CreatePost.route) {
                CreatePostScreen(discoverViewModel = discoverViewModel, navController = innerNavController, padding = padding, mapColorScheme = mapColorScheme)
            }
            composable(Screen.LocationPicker.route) {
                LocationPickerScreen(
                    navController = innerNavController,
                    initialPosition = userLocation ?: com.google.android.gms.maps.model.LatLng(54.9783, -1.6178),
                    mapColorScheme = mapColorScheme,
                    onLocationSelected = { latlng ->
                        // Store result in the CreatePost back-stack entry so
                        // CreatePostScreen can observe it via savedStateHandle.
                        innerNavController
                            .previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("picked_location", latlng)
                    }
                )
            }
            composable(Screen.AccountSettings.route) {
                AccountSettingsScreen(
                    navController = innerNavController,
                    authViewModel = authViewModel
                )
            }
            composable(Screen.ChangePassword.route) {
                ChangePasswordScreen(
                    navController = innerNavController,
                    authViewModel = authViewModel
                )
            }
            composable(Screen.MyPosts.route) {
                MyPostsScreen(
                    navController = innerNavController,
                    discoverViewModel = discoverViewModel
                )
            }
            composable(
                route = Screen.EditPost.route,
                arguments = listOf(navArgument("postId") { nullable = true })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId")
                val post by discoverViewModel.observePost(postId).collectAsState(null)
                post?.let {
                    EditPostScreen(
                        post = it,
                        discoverViewModel = discoverViewModel,
                        navController = innerNavController,
                        padding = padding,
                        mapColorScheme = mapColorScheme
                    )
                }
            }
        }
    }
}