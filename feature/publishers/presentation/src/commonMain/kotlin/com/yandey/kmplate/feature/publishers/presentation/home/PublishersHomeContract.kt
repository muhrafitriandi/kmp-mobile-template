package com.yandey.kmplate.feature.publishers.presentation.home

import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.withLocalRows
import com.yandey.kmplate.core.presentation.state.withRefresh
import com.yandey.kmplate.feature.publishers.presentation.model.PublisherUiModel

/** The list is the main content (ADR 0011); a refresh is a flag over it, never a state of its own. */
internal data class PublishersHomeUiState(
    val publishers: LoadState<List<PublisherUiModel>> = LoadState.Loading,
    /** A refresh runs, the user's or the screen's own. Over rows nothing shows it: see [isPullRefreshing]. */
    val isRefreshing: Boolean = false,
    /** The user pulled the list down, and that refresh still runs: the only one with an indicator. */
    val isPullRefreshing: Boolean = false,
) {
    /** The local source hasn't answered and nothing downloads: there is nothing to draw yet, for a moment. */
    val isReadingCache: Boolean get() = publishers == LoadState.Loading && !isRefreshing
}

/** The local list arrived: rows replace whatever was shown; no rows leave the decision to the refresh. */
internal fun PublishersHomeUiState.withPublishers(rows: List<PublisherUiModel>): PublishersHomeUiState =
    copy(publishers = publishers.withLocalRows(rows, refreshing = isRefreshing))

/** A refresh starts (shimmer unless rows are shown) or ends after the local list was read (nothing arrived: empty). */
internal fun PublishersHomeUiState.refreshing(busy: Boolean): PublishersHomeUiState = copy(
    isRefreshing = busy,
    isPullRefreshing = isPullRefreshing && busy,
    publishers = publishers.withRefresh(busy),
)

/** The user asked for a refresh: over rows the pull indicator shows until it ends; without any, the skeleton does. */
internal fun PublishersHomeUiState.refreshRequested(): PublishersHomeUiState = copy(isPullRefreshing = publishers is LoadState.Content)

internal sealed interface PublishersHomeUiEvent {
    /** The screen became visible, the first time or again. */
    data object ScreenStarted : PublishersHomeUiEvent

    /** The user pulled the list down or tapped Retry. */
    data object Refresh : PublishersHomeUiEvent

    data object BackClicked : PublishersHomeUiEvent
}

internal sealed interface PublishersHomeUiEffect {
    data object GoBack : PublishersHomeUiEffect
}