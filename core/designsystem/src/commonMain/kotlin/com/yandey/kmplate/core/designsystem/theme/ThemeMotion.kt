package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * The expressive motion, except in the frame that draws other theme colors: then colors change at once. [look] is what the
 * colors depend on.
 *
 * Material fades the colors of some components (top bar, clickable list item, text field, tab) to any new value, and text
 * and backgrounds don't fade. Without this, a theme change leaves those components behind the rest of the screen, and quick
 * changes keep them there: a dark bar over a light page, with text nobody can read (KMP-6302).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun themeMotion(look: Any): MotionScheme {
    var drawnLook by remember { mutableStateOf(look) }
    LaunchedEffect(look) {
        // The components start their color change after this composition, so the usual motion returns one frame later.
        withFrameNanos {}
        drawnLook = look
    }
    return if (look == drawnLook) MotionScheme.expressive() else InstantColors
}

/** Colors and opacity change at once; movement and size stay expressive. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object InstantColors : MotionScheme by MotionScheme.expressive() {
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}