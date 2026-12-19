package com.yandey.kmplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.yandey.kmplate.appearance.appearanceKnown
import com.yandey.kmplate.di.openDeepLink

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps Theme.App.Starting for Theme.App once the first frame is ready. The splash stays
        // until the stored theme is known (at most APPEARANCE_WAIT_LIMIT), so the first frame has it (ADR 0023).
        val themeKnown = appearanceKnown()
        installSplashScreen().setKeepOnScreenCondition { !themeKnown() }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            App()
        }
        // A link that started the app (not again after a configuration change), then links while it runs.
        if (savedInstanceState == null) intent?.dataString?.let(::openDeepLink)
        addOnNewIntentListener { newIntent -> newIntent.dataString?.let(::openDeepLink) }
    }
}