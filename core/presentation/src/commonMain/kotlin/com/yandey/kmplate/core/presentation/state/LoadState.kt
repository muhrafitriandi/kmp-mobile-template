package com.yandey.kmplate.core.presentation.state

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.presentation.text.UiText

/**
 * The main content of a screen whose content loads (ADR 0011). Secondary work over it (refresh, load more, submit) is a
 * flag next to it in the UiState, never a state of its own: a refresh keeps [Content], and a failure over [Content] is a
 * user message, not an [Error]. A screen with no loading phase (a form, settings) doesn't use it.
 */
@Immutable
public sealed interface LoadState<out T> {
    /** Nothing to show yet. The default of every `LoadState` field. */
    public data object Loading : LoadState<Nothing>

    /**
     * Something to show.
     *
     * @property value The loaded content.
     */
    public data class Content<T>(val value: T) : LoadState<T>

    /** Loaded, and there is nothing: its UI (illustration, call to action) differs from [Content]. */
    public data object Empty : LoadState<Nothing>

    /**
     * Loading failed with nothing to show: a full-screen error with retry.
     *
     * @property message What failed, for the error screen.
     */
    public data class Error(val message: UiText) : LoadState<Nothing>
}

/** The value of [LoadState.Content], or null in every other state. */
public fun <T> LoadState<T>.contentOrNull(): T? = (this as? LoadState.Content)?.value