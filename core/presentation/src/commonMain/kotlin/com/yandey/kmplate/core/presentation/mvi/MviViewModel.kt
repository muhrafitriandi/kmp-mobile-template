package com.yandey.kmplate.core.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base for every screen ViewModel (kmp-presentation-mvi): one [state], one [onEvent] entry point, one-off [effects].
 *
 * @param S the screen's UiState
 * @param E the screen's UiEvent
 * @param F the screen's UiEffect (`Nothing` when the screen has none)
 */
abstract class MviViewModel<S, E, F>(initialState: S) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<S> = mutableState.asStateFlow()

    // A Channel, not a SharedFlow: an effect sent while nobody collects (configuration change) waits and is delivered at most once.
    private val effectChannel = Channel<F>(Channel.BUFFERED)
    val effects: Flow<F> = effectChannel.receiveAsFlow()

    abstract fun onEvent(event: E)

    protected fun updateState(reduce: S.() -> S) = mutableState.update(reduce)

    /**
     * Suspends instead of dropping when the buffer is full. Not "never lost": pending sends die with [viewModelScope], and an
     * effect received just as the collector is cancelled is gone (kotlin-flows skill, "Channel" section).
     */
    protected fun sendEffect(effect: F) {
        viewModelScope.launch { effectChannel.send(effect) }
    }
}