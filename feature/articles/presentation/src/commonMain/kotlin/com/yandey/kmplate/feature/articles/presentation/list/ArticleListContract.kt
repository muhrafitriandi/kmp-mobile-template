package com.yandey.kmplate.feature.articles.presentation.list

import com.yandey.kmplate.core.presentation.paging.PagingState
import com.yandey.kmplate.core.presentation.search.SearchState
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

internal data class ArticleListUiState(
    /** The feed: the main content, stored page by page. */
    val articles: PagingState<ArticleUiModel> = PagingState(),
    /** The top bar's overflow menu (Settings, the samples) is open. */
    val menuOpen: Boolean = false,
    /** The search bar: while something is typed, its results replace the feed. */
    val search: SearchState<ArticleUiModel> = SearchState(),
)

internal sealed interface ArticleListUiEvent {
    /** The screen is visible again: the app came back to the foreground, or the user came back from another screen. */
    data object ScreenStarted : ArticleListUiEvent

    /** The user pulled the list down or tapped Retry. */
    data object Refresh : ArticleListUiEvent

    /** The list scrolled near its end, or its footer's retry. */
    data object LoadMore : ArticleListUiEvent

    data class ArticleClicked(val id: Long) : ArticleListUiEvent

    data class SearchChanged(val query: String) : ArticleListUiEvent

    /** The search results scrolled to their end, or their footer's retry. */
    data object SearchLoadMore : ArticleListUiEvent

    /** The search's error screen: search the same words again. */
    data object RetrySearch : ArticleListUiEvent

    data object MenuClicked : ArticleListUiEvent

    data object MenuDismissed : ArticleListUiEvent

    data object SettingsClicked : ArticleListUiEvent

    data object OnlineListClicked : ArticleListUiEvent

    data object FormSampleClicked : ArticleListUiEvent

    data object BackgroundTasksClicked : ArticleListUiEvent

    data object PublishersClicked : ArticleListUiEvent
}

internal sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data object OpenSettings : ArticleListUiEffect

    /** The same articles without storage: the online paging example. */
    data object OpenOnlineList : ArticleListUiEffect

    /** The registration sample: the form validation reference (ADR 0012). */
    data object OpenFormSample : ArticleListUiEffect

    /** The background-tasks sample (ADR 0017). */
    data object OpenBackgroundTasks : ArticleListUiEffect

    /** The publishers sample: an offline-first list without paging. */
    data object OpenPublishers : ArticleListUiEffect
}