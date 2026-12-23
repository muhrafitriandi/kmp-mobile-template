package com.yandey.kmplate.core.presentation.mvi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet

/**
 * A flow that `collectIntoState` folds into a ViewModel's state. `launchRefresh` waits for
 * [awaitFirstValue] before a refresh of the same data and for [awaitLatest] after it, so the screen decides that there is
 * nothing to show from what the refresh stored (kmp-presentation-mvi, "Offline-first lists").
 */
class Observation internal constructor() {
    private val requested = MutableStateFlow(FIRST_READ)
    private val answered = MutableStateFlow(NOT_READ)

    /** Suspends until the flow's first value is in the state; returns at once after that, or once the flow has ended. */
    suspend fun awaitFirstValue() {
        answered.first { it >= FIRST_READ }
    }

    /**
     * Reads the flow again and suspends until its current value is in the state (or it has ended). A write returns before
     * Room tells its running observers about it, but a new observer sees the write at once. Only for a flow that starts
     * with its current value (Room, DataStore, a `StateFlow`) and a reducer that replaces what was there.
     */
    suspend fun awaitLatest() {
        val read = requested.updateAndGet { it + 1 }
        answered.first { it >= read }
    }

    /** Collects [flow] into [onValue], starting over for every [awaitLatest]. */
    internal suspend fun <T> collect(flow: Flow<T>, onValue: (T) -> Unit) {
        requested.collectLatest { read ->
            flow.collect { value ->
                onValue(value)
                answered.value = read
            }
            answered.value = read // the flow ended, maybe without a value
        }
    }

    private companion object {
        const val NOT_READ = -1
        const val FIRST_READ = 0
    }
}