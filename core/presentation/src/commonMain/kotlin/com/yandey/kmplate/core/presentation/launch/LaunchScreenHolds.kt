package com.yandey.kmplate.core.presentation.launch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * The screens that still have nothing to draw while the app launches (one instance, bound by the app). The launch screen
 * stays until none is left, at most a moment, so the user goes from it straight to content or to a moving skeleton
 * (ADR 0023). A screen takes part with [HoldLaunchScreen].
 */
class LaunchScreenHolds {
    private val count = MutableStateFlow(0)

    /** Suspends until no screen holds the launch screen. */
    suspend fun awaitReleased() {
        count.first { it == 0 }
    }

    internal fun add() = count.update { it + 1 }

    internal fun remove() = count.update { it - 1 }
}

/**
 * Keeps the launch screen up [whileWaiting], if this screen is part of the first thing the user sees; later it does
 * nothing. For a screen that reads a local source and would be blank until it answers: call it in the Entry with
 * `state.isReadingCache`. Never for a download: that has a skeleton.
 */
@Composable
fun HoldLaunchScreen(holds: LaunchScreenHolds, whileWaiting: Boolean) {
    if (!whileWaiting) return
    DisposableEffect(holds) {
        holds.add()
        onDispose(holds::remove)
    }
}