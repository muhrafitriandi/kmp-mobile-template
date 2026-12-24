package com.yandey.kmplate.core.presentation.launch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * The content that still has nothing to draw while the app launches. The launch screen stays until none is left, at most
 * a moment, so the user goes from it straight to content or to a moving skeleton (ADR 0023). `StatefulContent` takes part
 * by itself: a feature never uses this.
 */
@Stable
class LaunchScreenHolds {
    private val count = MutableStateFlow(0)

    /** Suspends until nothing holds the launch screen. */
    suspend fun awaitReleased() {
        count.first { it == 0 }
    }

    internal fun add() = count.update { it + 1 }

    internal fun remove() = count.update { it - 1 }
}

/** Provided by the app shell. Null in previews and in tests of a single screen: there is no launch screen to hold. */
val LocalLaunchScreenHolds = staticCompositionLocalOf<LaunchScreenHolds?> { null }

/** Keeps the launch screen up for as long as this is in the composition. After the launch it does nothing. */
@Composable
internal fun HoldLaunchScreen() {
    val holds = LocalLaunchScreenHolds.current ?: return
    DisposableEffect(holds) {
        holds.add()
        println("PROBE applied feed HOLD added")
        onDispose(holds::remove)
    }
}