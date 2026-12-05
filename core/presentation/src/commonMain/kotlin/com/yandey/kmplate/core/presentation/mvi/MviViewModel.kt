package com.yandey.kmplate.core.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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

    // Jobs started by launchSingle / launchLatest, by key. Only touched on the main thread (onEvent and viewModelScope).
    private val keyedJobs = mutableMapOf<Any, Job>()

    abstract fun onEvent(event: E)

    protected fun updateState(reduce: S.() -> S) = mutableState.update(reduce)

    /**
     * Suspends instead of dropping when the buffer is full. Not "never lost": pending sends die with [viewModelScope], and an
     * effect received just as the collector is cancelled is gone (kotlin-flows skill, "Channel" section).
     */
    protected fun sendEffect(effect: F) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    /**
     * Starts [block] unless a job with the same [key] is still running; then the call is ignored and returns null. The
     * default for submit, refresh, load more and retry: a double tap or a repeated event runs the work once
     * (kmp-presentation-mvi, "Duplicate and concurrent events"). [key] is a constant per action, e.g. an `object` or enum.
     */
    protected fun launchSingle(key: Any, block: suspend CoroutineScope.() -> Unit): Job? {
        if (isRunning(key)) return null
        return viewModelScope.launch(block = block).also { track(key, it) }
    }

    /**
     * Cancels the running job with the same [key], then starts [block]: only the latest call finishes. For search and filter
     * input, where a newer value makes the older work useless.
     */
    protected fun launchLatest(key: Any, block: suspend CoroutineScope.() -> Unit): Job {
        keyedJobs[key]?.cancel()
        return viewModelScope.launch(block = block).also { track(key, it) }
    }

    /** Whether a job started with [key] is still running, e.g. to skip a load-more while a refresh replaces the list. */
    protected fun isRunning(key: Any): Boolean = keyedJobs[key]?.isActive == true

    private fun track(key: Any, job: Job) {
        // Main.immediate may already have finished the job: nothing to track then.
        if (!job.isActive) return
        keyedJobs[key] = job
        job.invokeOnCompletion { if (keyedJobs[key] === job) keyedJobs.remove(key) }
    }
}