package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Spacing scale from tokens.css (`--md-space-*`). Use these for padding and gaps instead of raw dp values. */
object Spacing {
    val None = 0.dp
    val Xxs = 2.dp
    val Xs = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
    val Xxxl = 48.dp
}

/** M3 elevation levels (tokens.css `--md-elevation-0..5`). */
object Elevation {
    val Level0 = 0.dp
    val Level1 = 1.dp
    val Level2 = 3.dp
    val Level3 = 6.dp
    val Level4 = 8.dp
    val Level5 = 12.dp
}

/** State layer opacities (tokens.css `--md-state-*`). */
object StateOpacity {
    const val HOVER = 0.08f
    const val FOCUS = 0.10f
    const val PRESSED = 0.10f
    const val DRAGGED = 0.16f
    const val DISABLED_CONTENT = 0.38f
    const val DISABLED_CONTAINER = 0.12f
}