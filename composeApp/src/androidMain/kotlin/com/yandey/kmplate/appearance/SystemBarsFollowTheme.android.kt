package com.yandey.kmplate.appearance

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.designsystem.theme.isDark

/** `enableEdgeToEdge` again, with the app's dark or light instead of the system's (MainActivity's first call uses the system's). */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val dark = themeMode.isDark(systemDark = isSystemInDarkTheme())
    LaunchedEffect(activity, dark) {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            // The scrims enableEdgeToEdge uses by default: 3-button navigation stays readable where icons can't change color.
            navigationBarStyle = SystemBarStyle.auto(LIGHT_NAVIGATION_SCRIM, DARK_NAVIGATION_SCRIM) { dark },
        )
    }
}

private val LIGHT_NAVIGATION_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_NAVIGATION_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)