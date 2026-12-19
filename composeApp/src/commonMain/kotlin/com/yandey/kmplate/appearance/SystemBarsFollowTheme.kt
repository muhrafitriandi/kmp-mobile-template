package com.yandey.kmplate.appearance

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.designsystem.theme.ThemeMode

/**
 * The status and navigation bar icons follow the app's [themeMode], not the system's: a dark app on a light system would
 * otherwise draw dark icons on its dark background (KMP-3703). The shell calls it once, next to `AppTheme`.
 */
@Composable
internal expect fun SystemBarsFollowTheme(themeMode: ThemeMode)