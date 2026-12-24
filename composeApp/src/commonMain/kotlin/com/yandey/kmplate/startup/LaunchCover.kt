package com.yandey.kmplate.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Remeasurement
import androidx.compose.ui.layout.RemeasurementModifier
import com.yandey.kmplate.core.presentation.launch.LaunchScreenHolds
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The longest the first screen may keep the launch screen up, after the [LaunchGate] opened. */
internal val FIRST_SCREEN_LIMIT: Duration = 2.seconds

/** Covers the screens until the first one has something to draw ([holds]), or [FIRST_SCREEN_LIMIT] has passed. */
@Stable
internal class LaunchCoverState {
    val holds = LaunchScreenHolds()

    var isCovering: Boolean by mutableStateOf(true)
        private set

    private var remeasurement: Remeasurement? = null

    /** For the layout around the screens. */
    val screens: Modifier = object : RemeasurementModifier {
        override fun onRemeasurementAvailable(remeasurement: Remeasurement) {
            this@LaunchCoverState.remeasurement = remeasurement
        }
    }

    suspend fun uncoverWhenReady() {
        withFrameNanos {} // the screens are in the composition now
        // A scaffold composes its content when it is measured. Android measures while drawing, and draws nothing as long as
        // the splash screen is held: without this, content that waits would only be known after the splash is gone.
        remeasurement?.forceRemeasure()
        withFrameNanos {}
        withTimeoutOrNull(FIRST_SCREEN_LIMIT) { holds.awaitReleased() }
        isCovering = false
    }
}

@Composable
internal fun rememberLaunchCoverState(): LaunchCoverState {
    val state = remember { LaunchCoverState() }
    LaunchedEffect(state) { state.uncoverWhenReady() }
    return state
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