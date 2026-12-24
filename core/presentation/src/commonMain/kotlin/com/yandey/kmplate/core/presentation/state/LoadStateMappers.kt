package com.yandey.kmplate.core.presentation.state

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [value] as content, or [LoadState.Empty] when it is null or [isEmpty] says so. */
fun <T : Any> loadStateOf(value: T?, isEmpty: (T) -> Boolean = { false }): LoadState<T> = if (value == null || isEmpty(value)) LoadState.Empty else LoadState.Content(value)

/**
 * A one-shot load: success is content or empty ([loadStateOf]), failure is [LoadState.Error]. [toMessage] is the error's
 * mapper: `DataError::toMessage` for a technical error, the feature's `<Feature>Error.toMessage()` otherwise.
 */
fun <T : Any, E : Error> Result<T?, E>.toLoadState(isEmpty: (T) -> Boolean = { false }, toMessage: (E) -> UiText): LoadState<T> = when (this) {
    is Result.Success -> loadStateOf(data, isEmpty)
    is Result.Failure -> LoadState.Error(toMessage(error))
}

/**
 * Observed data (`Flow<T>`, which never fails: kmp-clean-architecture) as content or empty. It never emits
 * [LoadState.Loading]: that is the state's default until the first value arrives.
 */
fun <T : Any> Flow<T?>.asLoadState(isEmpty: (T) -> Boolean = { false }): Flow<LoadState<T>> = map { loadStateOf(it, isEmpty) }

/**
 * An offline-first list (ADR 0011): the local source answered with [rows]. Rows are content; no rows
 * keep what is shown, so the screen's refresh decides between loading, empty and error, except that rows which are gone
 * are [LoadState.Loading] during a refresh ([refreshing]) and [LoadState.Empty] otherwise.
 */
fun <T> LoadState<List<T>>.withLocalRows(rows: List<T>, refreshing: Boolean): LoadState<List<T>> = when {
    rows.isNotEmpty() -> LoadState.Content(rows)
    this is LoadState.Content -> if (refreshing) LoadState.Loading else LoadState.Empty
    else -> this
}

/**
 * An offline-first item (a detail screen, ADR 0011): the local source answered with [value]. A value is content; none
 * keeps what is shown, so the screen's refresh decides between loading, empty and error, except that content which is
 * gone (removed by a refresh) is [LoadState.Empty].
 */
fun <T> LoadState<T>.withLocalValue(value: T?): LoadState<T> = when {
    value != null -> LoadState.Content(value)
    this is LoadState.Content -> LoadState.Empty
    else -> this
}

/**
 * An offline-first screen's refresh starts ([busy]: loading unless content is shown) or ends (still loading: nothing
 * arrived and nothing failed, so empty). Correct only when the state holds what the refresh stored, which
 * `MviViewModel.launchRefresh` takes care of (kmp-presentation-mvi, "Offline-first lists").
 */
fun <T> LoadState<T>.withRefresh(busy: Boolean): LoadState<T> = when {
    busy && this !is LoadState.Content -> LoadState.Loading
    !busy && this == LoadState.Loading -> LoadState.Empty
    else -> this
}