package com.yandey.kmplate.core.presentation.paging

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.mvi.Observation
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows [pager] in this ViewModel's state, online or offline-first alike (kmp-presentation-mvi, "Paged lists"), and loads
 * page one if there is none or it is old:
 *
 * ```
 * private val articles = bindPager(
 *     pager = getArticles().map { it.toUiModel() },
 *     toMessage = { it.toMessage() },
 *     onRefreshFailed = messages::post,
 * ) { copy(articles = it) }
 * ```
 *
 * Pass the screen's events on to the returned [PagedList]. It alone writes the [PagingState]: don't change it elsewhere.
 *
 * @param toMessage the error's mapper, for the error screen, the load-more footer and [onRefreshFailed]
 * @param onRefreshFailed shows why a refresh over items failed; with none shown, the message fills the screen instead
 * @param reduce puts the [PagingState] into the screen's state
 */
fun <S, Item, E : Error> MviViewModel<S, *, *>.bindPager(
    pager: Pager<Item, E>,
    toMessage: (E) -> UiText,
    onRefreshFailed: (UiText) -> Unit,
    reduce: S.(PagingState<Item>) -> S,
): PagedList<Item, E> = PagedList(viewModelScope, pager, toMessage, onRefreshFailed) { paging -> stateUpdater { reduce(paging) } }

/**
 * Runs a [Pager] for a ViewModel; made by [bindPager]. Call its functions on the main thread (from `onEvent`). A call for
 * work that already runs is ignored, so a double tap or a repeated event loads once.
 */
class PagedList<Item, E : Error> internal constructor(
    private val scope: CoroutineScope,
    private val pager: Pager<Item, E>,
    private val toMessage: (E) -> UiText,
    private val onRefreshFailed: (UiText) -> Unit,
    private val onChange: (PagingState<Item>) -> Unit,
) {
    private var state = PagingState<Item>()
    private val observation = Observation()
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        scope.launch { observation.collect(pager.data) { data -> change { withData(data) } } }
        refreshIfStale()
    }

    /** The screen is visible again: loads page one only if there is none or it is old. */
    fun refreshIfStale() {
        launchRefresh { pager.refreshIfStale() }
    }

    /** The user pulled the list down or tapped Retry: always loads page one. */
    fun refresh() {
        change { refreshRequested() }
        launchRefresh { pager.refresh() }
    }

    /** The list scrolled near its end, or its footer's retry: loads the next page if there is one. */
    fun loadMore() {
        // A page loaded while a refresh replaces the list belongs to the old list: the next scroll asks again.
        if (refreshJob.isRunning || loadMoreJob.isRunning || !state.hasMore) return
        loadMoreJob = scope.launch {
            change { copy(isLoadingMore = true, loadMoreError = null) }
            try {
                pager.loadNextPage().onFailure { error -> change { copy(loadMoreError = toMessage(error)) } }
            } finally {
                change { copy(isLoadingMore = false) }
            }
        }
    }

    // The order of MviViewModel.launchRefresh: the stored items are read first, so a list that has some shows no skeleton,
    // and the refresh ends once its items are in the state, so nothing flashes in between.
    private fun launchRefresh(load: suspend () -> EmptyResult<E>) {
        if (refreshJob.isRunning) return
        refreshJob = scope.launch {
            observation.awaitFirstValue()
            change { refreshing(busy = true) }
            try {
                val result = load()
                observation.awaitLatest()
                result.onFailure { error -> showRefreshError(toMessage(error)) }
            } finally {
                change { refreshing(busy = false) }
            }
        }
    }

    private fun showRefreshError(message: UiText) {
        if (state.items is LoadState.Content) onRefreshFailed(message) else change { copy(items = LoadState.Error(message)) }
    }

    private fun change(reduce: PagingState<Item>.() -> PagingState<Item>) {
        state = state.reduce()
        onChange(state)
    }

    private val Job?.isRunning: Boolean get() = this?.isActive == true
}