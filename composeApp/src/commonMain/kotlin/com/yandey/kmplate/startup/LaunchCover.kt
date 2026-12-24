package com.yandey.kmplate.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import com.yandey.kmplate.core.presentation.launch.LaunchScreenHolds
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The longest the first screen may keep the launch screen up, after the [LaunchGate] opened. */
internal val FIRST_SCREEN_LIMIT: Duration = 2.seconds

/** True until the first screen has something to draw ([LaunchScreenHolds]), or [FIRST_SCREEN_LIMIT] has passed. */
@Composable
internal fun rememberLaunchCovered(holds: LaunchScreenHolds): Boolean {
    var covered by remember { mutableStateOf(true) }
    LaunchedEffect(holds) {
        // A scaffold composes its content when it is measured, a step after the screen itself. After two frames the content
        // has said whether it waits.
        repeat(2) { withFrameNanos {} }
        withTimeoutOrNull(FIRST_SCREEN_LIMIT) { holds.awaitReleased() }
        covered = false
    }
    return covered
}

/**
 * The launch screen, continued: iOS takes its own down at the first frame, so this one, in the same color, hides the
 * screens while they get ready. On Android the splash screen is still in front, and leaves on [onGone]. That comes
 * before the frame without the cover is drawn, so nobody sees a frame of only background.
 */
@Composable
internal fun LaunchCover(onGone: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    DisposableEffect(Unit) { onDispose(onGone) }
}