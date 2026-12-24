package com.yandey.kmplate.core.presentation.state

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout

/**
 * From a skeleton to the content without a pause in the shimmer. Building a screen of rows in one frame takes long enough
 * to see: the animation runs on the same thread, so the skeleton stood still just before the content came (KMP-4803).
 * Here the content is built under the skeleton, a little taller each frame, so a lazy list adds a row or two at a time.
 * The skeleton goes when the content is whole.
 */
@Stable
internal class SkeletonHandover {
    private var builtSteps by mutableIntStateOf(STEPS)

    /** The content is there but not whole yet: the skeleton stays on top of it. */
    val isRunning: Boolean get() = builtSteps < STEPS

    /** Called while there is no content; [skeletonShown] is false when nothing was drawn that has to stay. */
    fun prepare(skeletonShown: Boolean) {
        builtSteps = if (skeletonShown) 0 else STEPS
    }

    suspend fun run() {
        while (isRunning) {
            withFrameNanos {}
            builtSteps++
            if (!isRunning) println("PROBE applied feed whole")
        }
    }

    /** Part of the height while the content is being built, and not placed: neither drawn nor read out yet. */
    fun Modifier.builtInSteps(): Modifier = layout { measurable, constraints ->
        val whole = !isRunning || !constraints.hasBoundedHeight
        val placeable = measurable.measure(if (whole) constraints else constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight * builtSteps / STEPS))
        layout(placeable.width, placeable.height) { if (!isRunning) placeable.place(0, 0) }
    }

    private companion object {
        /** Frames for a phone screen of rows: one or two rows each, and too short a time to notice. */
        const val STEPS = 10
    }
}

@Composable
internal fun rememberSkeletonHandover(state: LoadState<*>, showLoading: Boolean): SkeletonHandover {
    val handover = remember { SkeletonHandover() }
    SideEffect { if (state !is LoadState.Content) handover.prepare(skeletonShown = state == LoadState.Loading && showLoading) }
    return handover
}

/** [content], built in steps when a skeleton is on screen and at once otherwise. */
@Composable
internal fun HandedOverContent(handover: SkeletonHandover, content: @Composable () -> Unit) {
    LaunchedEffect(handover) { handover.run() }
    Box(with(handover) { Modifier.builtInSteps() }) { content() }
}