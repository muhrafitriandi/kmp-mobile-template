package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing scale from tokens.css (`--md-space-*`). Use these for padding and gaps instead of raw dp values. */
object Spacing {
    /** `--md-space-none`: 0 dp. */
    val None: Dp = 0.dp

    /** `--md-space-xxs`: 2 dp. */
    val Xxs: Dp = 2.dp

    /** `--md-space-xs`: 4 dp. */
    val Xs: Dp = 4.dp

    /** `--md-space-s`: 8 dp. */
    val S: Dp = 8.dp

    /** `--md-space-m`: 12 dp. */
    val M: Dp = 12.dp

    /** `--md-space-l`: 16 dp. */
    val L: Dp = 16.dp

    /** `--md-space-xl`: 24 dp. */
    val Xl: Dp = 24.dp

    /** `--md-space-xxl`: 32 dp. */
    val Xxl: Dp = 32.dp

    /** `--md-space-xxxl`: 48 dp. */
    val Xxxl: Dp = 48.dp
}

/** M3 elevation levels (tokens.css `--md-elevation-0..5`). */
object Elevation {
    /** `--md-elevation-0`: 0 dp. */
    val Level0: Dp = 0.dp

    /** `--md-elevation-1`: 1 dp. */
    val Level1: Dp = 1.dp

    /** `--md-elevation-2`: 3 dp. */
    val Level2: Dp = 3.dp

    /** `--md-elevation-3`: 6 dp. */
    val Level3: Dp = 6.dp

    /** `--md-elevation-4`: 8 dp. */
    val Level4: Dp = 8.dp

    /** `--md-elevation-5`: 12 dp. */
    val Level5: Dp = 12.dp
}

/** State layer opacities (tokens.css `--md-state-*`). */
object StateOpacity {
    /** `--md-state-hover`: 0.08. */
    const val HOVER: Float = 0.08f

    /** `--md-state-focus`: 0.10. */
    const val FOCUS: Float = 0.10f

    /** `--md-state-pressed`: 0.10. */
    const val PRESSED: Float = 0.10f

    /** `--md-state-dragged`: 0.16. */
    const val DRAGGED: Float = 0.16f

    /** Opacity of disabled content (M3; not a CSS token): 0.38. */
    const val DISABLED_CONTENT: Float = 0.38f

    /** Opacity of disabled container (M3; not a CSS token): 0.12. */
    const val DISABLED_CONTAINER: Float = 0.12f
}