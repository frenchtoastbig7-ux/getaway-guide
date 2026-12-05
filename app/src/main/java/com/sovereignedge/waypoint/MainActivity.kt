package com.sovereignedge.waypoint

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.waypoint.ui.AppRoot
import com.sovereignedge.waypoint.ui.isDarkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as GuideApp
        // Debug builds: `adb shell am start -a com.sovereignedge.waypoint.SEED_DEMO -n <pkg>/com.sovereignedge.waypoint.MainActivity`.
        if (BuildConfig.DEBUG && intent?.action == "com.sovereignedge.waypoint.SEED_DEMO") {
            app.scope.launch { app.seedDemo() }
        }
        if (BuildConfig.DEBUG && intent?.action == "com.sovereignedge.waypoint.SEED_SHOWCASE") {
            app.scope.launch { app.seedShowcase() }
        }
        // Debug builds: `-a com.sovereignedge.waypoint.XBOX_DEMO --es unlocked "Name one|Name two"` shows the sync review.
        if (BuildConfig.DEBUG && intent?.action == "com.sovereignedge.waypoint.XBOX_DEMO") {
            app.xbox.demo(app.settings.current.activePlaythrough, intent.getStringExtra("unlocked").orEmpty().split('|').filter { it.isNotBlank() })
        }
        // The Microsoft sign-in page comes back to the app through a link of its own.
        if (savedInstanceState == null) app.xbox.onRedirect(intent?.data)
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            val dark = isDarkTheme(settings.themeMode)
            // Status and navigation bar icons must match the app theme even when it differs from the OS setting.
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            AppRoot(app)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        (application as GuideApp).xbox.onRedirect(intent.data)
    }
}
