package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing scale from tokens.css (`--md-space-*`). Use these for padding and gaps instead of raw dp values. */
public object Spacing {
    public val None: Dp = 0.dp
    public val Xxs: Dp = 2.dp
    public val Xs: Dp = 4.dp
    public val S: Dp = 8.dp
    public val M: Dp = 12.dp
    public val L: Dp = 16.dp
    public val Xl: Dp = 24.dp
    public val Xxl: Dp = 32.dp
    public val Xxxl: Dp = 48.dp
}

/** M3 elevation levels (tokens.css `--md-elevation-0..5`). */
public object Elevation {
    public val Level0: Dp = 0.dp
    public val Level1: Dp = 1.dp
    public val Level2: Dp = 3.dp
    public val Level3: Dp = 6.dp
    public val Level4: Dp = 8.dp
    public val Level5: Dp = 12.dp
}

/** State layer opacities (tokens.css `--md-state-*`). */
public object StateOpacity {
    public const val HOVER: Float = 0.08f
    public const val FOCUS: Float = 0.10f
    public const val PRESSED: Float = 0.10f
    public const val DRAGGED: Float = 0.16f
    public const val DISABLED_CONTENT: Float = 0.38f
    public const val DISABLED_CONTAINER: Float = 0.12f
}