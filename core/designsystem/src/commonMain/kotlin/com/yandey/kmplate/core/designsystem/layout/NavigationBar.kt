package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable

/**
 * The part of the screen's bottom that content stays out of, so the theme's background shows there: Android's navigation bar,
 * which Android itself no longer colors (the app draws behind it since Android 15). Nothing on iOS: content runs
 * on behind the home indicator there, as in every iOS app.
 */
internal expect val solidNavigationBar: WindowInsets
    @Composable get

/**
 * Call it in the content of a sheet that reaches the bottom of the screen. The sheet has a window of its own, and Android lays
 * a gray veil over the navigation bar's buttons in it; without the veil the bar has the sheet's color.
 */
@Composable
internal expect fun SheetColoredNavigationBar()