package com.yandey.kmplate

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.yandey.kmplate.core.platform.language.applyLanguageSetting
import com.yandey.kmplate.di.openDeepLink
import com.yandey.kmplate.integrity.hideOverlays

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyLanguageSetting()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: swaps Theme.App.Starting for Theme.App once the first frame is ready. The splash stays
        // until the first screen has something to draw, at most a few seconds (ADR 0023).
        var firstScreen = false
        installSplashScreen().setKeepOnScreenCondition { !firstScreen }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hideOverlays()

        setContent {
            App(onFirstScreen = { firstScreen = true })
        }
        // A link that started the app (not again after a configuration change), then links while it runs.
        if (savedInstanceState == null) intent?.dataString?.let(::openDeepLink)
        addOnNewIntentListener { newIntent -> newIntent.dataString?.let(::openDeepLink) }
    }
}