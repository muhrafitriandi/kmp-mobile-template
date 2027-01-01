package com.yandey.kmplate.core.presentation.mvi

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.memory.LeakWatch
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.onFailure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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

    /** The screen's state. Collect it with `collectAsStateWithLifecycle`. */
    val state: StateFlow<S> = mutableState.asStateFlow()

    // A Channel, not a SharedFlow: an effect sent while nobody collects (configuration change) waits and is delivered at most once.
    private val effectChannel = Channel<F>(Channel.BUFFERED)

    /** One-off effects (navigation, a message), each delivered at most once. Collect them with `ObserveEffects`. */
    val effects: Flow<F> = effectChannel.receiveAsFlow()

    init {
        // Not onCleared: a subclass that overrides it without calling super would switch the leak checks off.
        addCloseable(AutoCloseable { LeakWatch.expectReleased(this) })
    }

    // Jobs started by launchSingle / launchLatest, by key. Only touched on the main thread (onEvent and viewModelScope).
    private val keyedJobs = mutableMapOf<Any, Job>()

    /** Handles one event from the screen. Called on the main thread. */
    abstract fun onEvent(event: E)

    protected fun updateState(reduce: S.() -> S): Unit = mutableState.update(reduce)

    // updateState for bindPager: an extension can't call a protected function.
    internal val stateUpdater: (S.() -> S) -> Unit = ::updateState

    /**
     * Folds every value of [flow] into the state with [reduce], for as long as the ViewModel lives. For observed data:
     * `collectIntoState(observeFeed()) { feed -> copy(articles = feed.articles) }`. A refresh of the same data calls
     * [launchRefresh] with the returned [Observation].
     */
    protected fun <T> collectIntoState(flow: Flow<T>, reduce: S.(T) -> S): Observation {
        val observation = Observation()
        viewModelScope.launch { observation.collect(flow) { value -> updateState { reduce(value) } } }
        return observation
    }

    /**
     * Keeps one declared field in [handle] under [key], so it survives process death on Android. **iOS loses it** when the process ends:
     * input that must survive there too goes to a temporary store (kmp-data-layer, "What survives when the user leaves").
     * A saved value is restored into the state now with [restore], and every later change of [field] is saved. Only for short
     * user input that can't be reloaded, and only types both platforms can save (primitives, `String`, lists of those).
     */
    protected fun <T> saveInHandle(
        handle: SavedStateHandle,
        key: String,
        field: (S) -> T,
        restore: S.(T) -> S,
    ) {
        // The handle holds only values this function wrote, all of type T.
        if (key in handle) updateState { restore(handle.get<T>(key) as T) }
        // drop(1): the current value is either the restored one or the default, neither of which needs saving.
        state.map(field).distinctUntilChanged().drop(1).onEach { handle[key] = it }.launchIn(viewModelScope)
    }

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
     * [launchSingle] with a busy flag: [busy] sets it to true before [block] and back to false when it ends, also on failure
     * or cancellation. `launchSingle(Work.REFRESH, busy = { copy(isRefreshing = it) }) { refresh() }` replaces a hand-written
     * `try/finally`. An ignored call (the job still runs) leaves the flag alone.
     */
    protected fun launchSingle(
        key: Any,
        busy: S.(Boolean) -> S,
        block: suspend CoroutineScope.() -> Unit,
    ): Job? = launchSingle(key) {
        mutableState.whileBusy(busy) { block() }
    }

    /**
     * Refreshes what [observation] shows, the whole rule for an offline-first screen in one place (kmp-presentation-mvi,
     * "Offline-first lists"). [refresh] starts once the local source has answered, so [busy] is only set with nothing
     * cached or over content: a screen that draws its skeleton while busy shows none for cached data. It ends once the
     * state holds what [refresh] stored, so nothing flashes in between; only then [onFailure] judges what is shown. Runs
     * once per [key], like [launchSingle].
     */
    protected fun <E : Error> launchRefresh(
        key: Any,
        observation: Observation,
        busy: S.(Boolean) -> S,
        refresh: suspend () -> EmptyResult<E>,
        onFailure: (E) -> Unit,
    ): Job? = launchSingle(key) {
        observation.awaitFirstValue()
        mutableState.whileBusy(busy) {
            val result = refresh()
            observation.awaitLatest()
            result.onFailure(onFailure)
        }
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

/** Sets the [busy] flag for as long as [block] runs, also when it fails or is cancelled. */
private suspend fun <S> MutableStateFlow<S>.whileBusy(busy: S.(Boolean) -> S, block: suspend () -> Unit) {
    update { it.busy(true) }
    try {
        block()
    } finally {
        update { it.busy(false) }
    }
}