package com.narrai.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.rememberNavController
import com.narrai.app.data.local.prefs.AppLockManager
import com.narrai.app.data.local.prefs.NavigationPrefs
import com.narrai.app.data.local.prefs.NarraiSecurityManager
import com.narrai.app.data.local.prefs.PinManager
import com.narrai.app.ui.theme.NarrAITheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private lateinit var navigationPrefs: NavigationPrefs
    private lateinit var pinManager: PinManager
    private lateinit var securityManager: NarraiSecurityManager
    private lateinit var appLockManager: AppLockManager

    private val lockTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        navigationPrefs = NavigationPrefs(this)
        pinManager = PinManager(this)
        securityManager = NarraiSecurityManager(this)
        appLockManager = AppLockManager(this)

        enableEdgeToEdge()
        setContent {
            NarrAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    // Simple: Always start at Dashboard if no PIN, otherwise PIN screen
                    val startDestination = if (securityManager.isAppLockEnabled() && pinManager.hasPin()) {
                        Screen.Pin.route
                    } else {
                        Screen.Dashboard.route
                    }

                    NarrAINavHost(
                        navController = navController,
                        pinManager = pinManager,
                        appLockManager = appLockManager,
                        securityManager = securityManager,
                        lockTrigger = lockTrigger,
                        navigationPrefs = navigationPrefs,
                        startDestination = startDestination
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (securityManager.isAppLockEnabled() && pinManager.hasPin()) {
            appLockManager.markBackgrounded()
        }
    }

    override fun onStart() {
        super.onStart()
        if (securityManager.isAppLockEnabled() && pinManager.hasPin()) {
            lockTrigger.intValue++
        }
    }
}