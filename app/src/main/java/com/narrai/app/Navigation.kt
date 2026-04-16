package com.narrai.app

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.narrai.app.data.local.prefs.AppLockManager
import com.narrai.app.data.local.prefs.NarraiSecurityManager
import com.narrai.app.data.local.prefs.NavigationPrefs
import com.narrai.app.data.local.prefs.PinManager
import com.narrai.app.presentation.ai.AiScreen
import com.narrai.app.presentation.auth.PinEntryScreen
import com.narrai.app.presentation.editor.EditorScreen
import com.narrai.app.presentation.home.CalendarScreen
import com.narrai.app.presentation.home.DashboardScreen
import com.narrai.app.presentation.home.MenuScreen
import com.narrai.app.presentation.home.ProfileScreen
import com.narrai.app.presentation.home.TrashScreen
import com.narrai.app.presentation.home.WorkDetailScreen
import com.narrai.app.presentation.settings.RemindersScreen
import com.narrai.app.presentation.settings.SecurityScreen
import com.narrai.app.presentation.settings.SettingsScreen

sealed class Screen(val route: String) {
    data object Pin : Screen("pin")
    data object Dashboard : Screen("dashboard")
    data object Calendar : Screen("calendar")
    data object Editor : Screen("editor?date={date}&workId={workId}")
    data object WorkDetail : Screen("work_detail/{workId}?readOnly={readOnly}")
    data object AiChat : Screen("ai_chat?workId={workId}")
    data object Settings : Screen("settings")
    data object Security : Screen("security")
    data object Reminders : Screen("reminders")
    data object Profile : Screen("profile")
    data object Trash : Screen("trash")
    data object Menu : Screen("menu")
}

@Composable
fun NarrAINavHost(
    navController: NavHostController = rememberNavController(),
    pinManager: PinManager,
    appLockManager: AppLockManager,
    securityManager: NarraiSecurityManager,
    startDestination: String,
    navigationPrefs: NavigationPrefs
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Continuously save the current route so we always know where we were
    LaunchedEffect(currentBackStackEntry) {
        val entry = currentBackStackEntry ?: return@LaunchedEffect
        val template = entry.destination.route ?: return@LaunchedEffect

        // Exclude temporary or auth screens
        if (template == Screen.Pin.route ||
            template == Screen.AiChat.route ||
            template == Screen.WorkDetail.route) {
            return@LaunchedEffect
        }

        // Reconstruct the actual route string including arguments for robust restoration
        if (template == Screen.Editor.route) {
            val date = entry.arguments?.getLong("date") ?: 0L
            val workId = entry.arguments?.getString("workId") ?: ""
            val actualRoute = "editor?date=$date&workId=$workId"
            navigationPrefs.saveLastRoute(actualRoute, workId, date)
        } else {
            navigationPrefs.saveLastRoute(template)
        }
    }

    // Flawless App Lock Lifecycle Tracker
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Lock the app the exact moment it goes to the background
                if (securityManager.isAppLockEnabled() && pinManager.hasPin()) {
                    appLockManager.markBackgrounded()
                }
            } else if (event == Lifecycle.Event.ON_START) {
                // Check if the user needs to be intercepted upon returning
                if (securityManager.isAppLockEnabled() && pinManager.hasPin()) {
                    if (appLockManager.isLockedOut()) {
                        appLockManager.clearLock()
                        if (navController.currentDestination?.route != Screen.Pin.route) {
                            navController.navigate(Screen.Pin.route) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Pin.route) {
            // Determine the valid fallback route, verifying it is a known persistent screen
            val lastRoute = navigationPrefs.getLastRoute()
            val isValid = lastRoute == Screen.Dashboard.route ||
                    lastRoute == Screen.Calendar.route ||
                    lastRoute == Screen.Settings.route ||
                    lastRoute == Screen.Security.route ||
                    lastRoute == Screen.Reminders.route ||
                    lastRoute == Screen.Profile.route ||
                    lastRoute == Screen.Trash.route ||
                    lastRoute == Screen.Menu.route ||
                    lastRoute.startsWith("editor?")

            val targetRoute = if (isValid && lastRoute.isNotEmpty()) lastRoute else Screen.Dashboard.route

            PinEntryScreen(
                navController = navController,
                pinManager = pinManager,
                securityManager = securityManager,
                onSuccessDestination = targetRoute
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(navController = navController)
        }

        composable(Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }

        composable(Screen.Security.route) {
            SecurityScreen(navController = navController)
        }

        composable(Screen.Reminders.route) {
            RemindersScreen(navController = navController)
        }

        composable(Screen.Menu.route) {
            MenuScreen(navController = navController)
        }

        composable(Screen.Calendar.route) {
            CalendarScreen(navController = navController)
        }

        composable(Screen.Profile.route) {
            ProfileScreen(navController = navController)
        }

        composable(Screen.Trash.route) {
            TrashScreen(navController = navController)
        }

        composable(Screen.AiChat.route) { backStackEntry ->
            val workId = backStackEntry.arguments?.getString("workId") ?: ""
            AiScreen(navController = navController, workId = workId)
        }

        composable(
            route = Screen.Editor.route,
            arguments = listOf(
                navArgument("date") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("workId") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val date = backStackEntry.arguments?.getLong("date") ?: navigationPrefs.getLastSelectedDate()
            val workId = backStackEntry.arguments?.getString("workId") ?: navigationPrefs.getLastWorkId()
            EditorScreen(
                navController = navController,
                selectedDate = date,
                workId = workId
            )
        }

        composable(
            route = Screen.WorkDetail.route,
            arguments = listOf(
                navArgument("workId") { type = NavType.StringType },
                navArgument("readOnly") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val workId = backStackEntry.arguments?.getString("workId") ?: return@composable
            val readOnly = backStackEntry.arguments?.getBoolean("readOnly") ?: false
            WorkDetailScreen(
                workId = workId,
                readOnly = readOnly,
                navController = navController
            )
        }
    }
}