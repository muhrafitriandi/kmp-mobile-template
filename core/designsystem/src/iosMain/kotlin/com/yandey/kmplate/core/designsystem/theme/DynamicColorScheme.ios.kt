package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/** iOS has no wallpaper-based colors. */
actual val isDynamicColorAvailable: Boolean = false

@Composable
internal actual fun dynamicColorScheme(dark: Boolean): ColorScheme? = null