package com.yandey.kmplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yandey.kmplate.di.openDeepLink

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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