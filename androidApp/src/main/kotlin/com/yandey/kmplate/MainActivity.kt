package com.yandey.kmplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.yandey.kmplate.di.openDeepLink
import com.yandey.kmplate.integrity.hideOverlays
import com.yandey.kmplate.startup.launchGateOpen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps Theme.App.Starting for Theme.App once the first frame is ready. The splash stays
        // until the preloaded stores are read (at most LaunchGate.LIMIT), so the first frame has their values (ADR 0023).
        Probe.start()
        val launched = launchGateOpen()
        installSplashScreen().setKeepOnScreenCondition { !launched() }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hideOverlays()

        setContent {
            App()
        }
        // A link that started the app (not again after a configuration change), then links while it runs.
        if (savedInstanceState == null) intent?.dataString?.let(::openDeepLink)
        addOnNewIntentListener { newIntent -> newIntent.dataString?.let(::openDeepLink) }
    }
}