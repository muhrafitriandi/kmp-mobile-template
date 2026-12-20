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

/**
 * `enableEdgeToEdge` again, with the app's dark or light instead of the system's (MainActivity's first call uses the
 * system's). Both bars are fully transparent: screens draw behind them (`ScreenScaffold`). `light`/`dark` rather than
 * `auto` also turn off the scrim Android adds behind 3-button navigation, so every navigation mode looks the same; the
 * icons follow the app's theme, which keeps them readable on its background.
 */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val dark = themeMode.isDark(systemDark = isSystemInDarkTheme())
    LaunchedEffect(activity, dark) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}