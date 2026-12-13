package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** Light or dark: follow the system, or force one. */
public enum class ThemeMode { SYSTEM, LIGHT, DARK }

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * The only place that picks a color scheme. Dynamic color (Android 12+) wins when enabled and available; otherwise the
 * scheme generated from the design system spec (seed #6750A4). Success/warning/info come from [AppTheme.extendedColors].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = (if (dynamicColor) dynamicColorScheme(dark) else null) ?: if (dark) DarkColors else LightColors
    CompositionLocalProvider(LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}

/** Theme values that `MaterialTheme` has no slot for. */
public object AppTheme {
    /** Success, warning and info roles: M3 has no slots for them. */
    public val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

/** Android 12+: the wallpaper-based scheme. Elsewhere null, so [AppTheme] falls back to the generated scheme. */
@Composable
internal expect fun dynamicColorScheme(dark: Boolean): ColorScheme?