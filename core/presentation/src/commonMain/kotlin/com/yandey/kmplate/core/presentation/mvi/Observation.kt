package com.yandey.kmplate.core.presentation.mvi

import kotlinx.coroutines.CompletableDeferred

/**
 * A flow that `collectIntoState` folds into a ViewModel's state. A command that refreshes what the flow reads waits for
 * [awaitFirstValue] before it ends, so the screen never decides there is nothing to show before the local source has
 * answered once (kmp-presentation-mvi, "Offline-first lists").
 */
class Observation internal constructor(private val firstValue: CompletableDeferred<Unit>) {
    /** Suspends until the flow's first value is in the state; returns at once after that, or once the flow has ended. */
    suspend fun awaitFirstValue() {
        firstValue.await()
    }
}