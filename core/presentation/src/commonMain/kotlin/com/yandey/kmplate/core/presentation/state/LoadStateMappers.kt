package com.yandey.kmplate.core.presentation.state

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [value] as content, or [LoadState.Empty] when it is null or [isEmpty] says so. */
public fun <T : Any> loadStateOf(value: T?, isEmpty: (T) -> Boolean = { false }): LoadState<T> = if (value == null || isEmpty(value)) LoadState.Empty else LoadState.Content(value)

/**
 * A one-shot load: success is content or empty ([loadStateOf]), failure is [LoadState.Error]. [toMessage] is the error's
 * mapper: `DataError::toMessage` for a technical error, the feature's `<Feature>Error.toMessage()` otherwise.
 */
public fun <T : Any, E : Error> Result<T?, E>.toLoadState(isEmpty: (T) -> Boolean = { false }, toMessage: (E) -> UiText): LoadState<T> = when (this) {
    is Result.Success -> loadStateOf(data, isEmpty)
    is Result.Failure -> LoadState.Error(toMessage(error))
}

/**
 * Observed data (`Flow<T>`, which never fails: kmp-clean-architecture) as content or empty. It never emits
 * [LoadState.Loading]: that is the state's default until the first value arrives.
 */
public fun <T : Any> Flow<T?>.asLoadState(isEmpty: (T) -> Boolean = { false }): Flow<LoadState<T>> = map { loadStateOf(it, isEmpty) }