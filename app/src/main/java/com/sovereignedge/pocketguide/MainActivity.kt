package com.sovereignedge.pocketguide

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.pocketguide.ui.AppRoot
import com.sovereignedge.pocketguide.ui.isDarkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as GuideApp
        // Debug builds: `adb shell am start -a com.sovereignedge.pocketguide.SEED_DEMO -n <pkg>/com.sovereignedge.pocketguide.MainActivity`.
        if (BuildConfig.DEBUG && intent?.action == "com.sovereignedge.pocketguide.SEED_DEMO") {
            app.scope.launch { app.seedDemo() }
        }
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
}
