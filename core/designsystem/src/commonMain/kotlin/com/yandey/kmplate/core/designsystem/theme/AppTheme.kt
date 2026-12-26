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
import com.yandey.kmplate.core.designsystem.component.ShimmerEffect

/** Light or dark: follow the system, or force one. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Whether this mode draws dark, given whether the system is dark: [AppTheme] and the system bars use the same rule. */
fun ThemeMode.isDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

internal val LocalShimmerEffect = staticCompositionLocalOf<ShimmerEffect> { ShimmerEffect.Sweep() }

/**
 * The only place that picks a color scheme. Dynamic color (Android 12+) wins when enabled and available; otherwise the
 * scheme generated from the design system spec (seed #6750A4). Success/warning/info come from [AppTheme.extendedColors].
 * [shimmerEffect] is how every placeholder shimmers unless one says otherwise ([AppTheme.shimmerEffect]); pass
 * `ShimmerEffect.None` for reduced motion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    shimmerEffect: ShimmerEffect = ShimmerEffect.Sweep(),
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark(systemDark = isSystemInDarkTheme())
    val colorScheme = (if (dynamicColor) dynamicColorScheme(dark) else null) ?: if (dark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors,
        LocalShimmerEffect provides shimmerEffect,
    ) {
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
object AppTheme {
    /** Success, warning and info roles: M3 has no slots for them. */
    val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current

    /** How placeholders shimmer by default (`AppTheme(shimmerEffect = …)`). */
    val shimmerEffect: ShimmerEffect
        @Composable @ReadOnlyComposable
        get() = LocalShimmerEffect.current
}

/** Whether this device has wallpaper-based colors: Android 12 and later. Where it hasn't, don't offer the user a choice for them. */
expect val isDynamicColorAvailable: Boolean

/** The wallpaper-based scheme, or null without [isDynamicColorAvailable]: [AppTheme] then uses the generated scheme. */
@Composable
internal expect fun dynamicColorScheme(dark: Boolean): ColorScheme?