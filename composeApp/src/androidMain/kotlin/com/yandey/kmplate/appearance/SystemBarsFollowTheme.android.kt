package com.yandey.kmplate.appearance

import android.content.res.Configuration
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.designsystem.theme.isDark

/**
 * `enableEdgeToEdge` again, with the app's dark or light instead of the system's (MainActivity's first call uses the
 * system's). Both bars are fully transparent, and `ScreenScaffold` puts the theme's background behind them: since Android 15 an app
 * can't color them any other way. `light`/`dark` rather than
 * `auto` also turn off the scrim Android adds behind 3-button navigation, so every navigation mode looks the same; the
 * icons follow the app's theme, which keeps them readable on its background.
 */
@Composable
internal actual fun SystemBarsFollowTheme(themeMode: ThemeMode) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val dark = themeMode.isDark(systemDark = isSystemInDarkTheme())
    DisposableEffect(activity, dark) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        val setStyle = { activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style) }
        setStyle()
        val decor = activity.window.decorView as ViewGroup
        val listener = ConfigurationListener(activity, setStyle)
        decor.addView(listener)
        onDispose { decor.removeView(listener) }
    }
}

/**
 * Calls [onChange] for a change the activity handles itself, such as the app's language. `enableEdgeToEdge` has a view like
 * this one, which then sets the style of its first call again: the system's. This view is added after it, so it is told
 * after it, before anything is drawn.
 */
private class ConfigurationListener(
    activity: ComponentActivity,
    private val onChange: () -> Unit,
) : View(activity) {
    init {
        visibility = GONE
    }

    override fun onConfigurationChanged(newConfig: Configuration) = onChange()
}