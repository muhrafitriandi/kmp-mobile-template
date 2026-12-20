package com.yandey.kmplate.feature.articles.presentation.list

import com.yandey.kmplate.core.presentation.search.SearchState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.state.withLocalRows
import com.yandey.kmplate.core.presentation.state.withRefresh
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

/** The feed is the main content (ADR 0011); refresh and load more are flags over it, never a state of their own. */
internal data class ArticleListUiState(
    val articles: LoadState<List<ArticleUiModel>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    /** A page failed to load: the list stays, and its footer offers a retry. */
    val loadMoreError: UiText? = null,
    /** The top bar's overflow menu (Settings, the samples) is open. */
    val menuOpen: Boolean = false,
    /** The search bar: while something is typed, its results replace the feed. */
    val search: SearchState<ArticleUiModel> = SearchState(),
) {
    /** Another page exists: something is listed and the end isn't reached (kmp-data-layer skill, "pagination" section). */
    val hasMore: Boolean get() = !articles.contentOrNull().isNullOrEmpty() && !endReached
}

/** The cached feed arrived: articles replace whatever was shown; an empty feed waits for a running refresh, or keeps its error. */
internal fun ArticleListUiState.withFeed(feed: List<ArticleUiModel>, endReached: Boolean): ArticleListUiState = copy(
    articles = articles.withLocalRows(feed, refreshing = isRefreshing),
    endReached = endReached,
)

/** A refresh starts (shimmer unless articles are shown) or ends after the cache was read (nothing arrived: empty). */
internal fun ArticleListUiState.refreshing(busy: Boolean): ArticleListUiState = copy(
    isRefreshing = busy,
    loadMoreError = loadMoreError.takeUnless { busy },
    articles = articles.withRefresh(busy),
)

internal sealed interface ArticleListUiEvent {
    /** The screen is visible again: the app came back to the foreground, or the user came back from another screen. */
    data object ScreenStarted : ArticleListUiEvent

    data object Refresh : ArticleListUiEvent

    data object LoadMore : ArticleListUiEvent

    data object RetryLoadMore : ArticleListUiEvent

    data class ArticleClicked(val id: Long) : ArticleListUiEvent

    data class SearchChanged(val query: String) : ArticleListUiEvent

    /** The search results scrolled to their end, or their footer's retry. */
    data object SearchLoadMore : ArticleListUiEvent

    /** The search's error screen: search the same words again. */
    data object RetrySearch : ArticleListUiEvent

    data object MenuClicked : ArticleListUiEvent

    data object MenuDismissed : ArticleListUiEvent

    data object SettingsClicked : ArticleListUiEvent

    data object FormSampleClicked : ArticleListUiEvent

    data object BackgroundTasksClicked : ArticleListUiEvent
}

internal sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data object OpenSettings : ArticleListUiEffect

    /** The registration sample: the form validation reference (ADR 0012). */
    data object OpenFormSample : ArticleListUiEffect

    /** The background-tasks sample (ADR 0017). */
    data object OpenBackgroundTasks : ArticleListUiEffect
}