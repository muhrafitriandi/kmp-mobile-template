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

    data class MenuItemClicked(val item: ArticleListMenuItem) : ArticleListUiEvent
}

internal sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data class OpenMenuItem(val item: ArticleListMenuItem) : ArticleListUiEffect
}

/** What the overflow menu opens (ADR 0013), in its order: Settings and the samples. */
internal enum class ArticleListMenuItem {
    SETTINGS,

    /** The same articles without storage: the online paging sample. */
    ONLINE_LIST,

    /** The registration sample: the form validation reference (ADR 0012). */
    FORM,

    /** The background-tasks sample (ADR 0017). */
    BACKGROUND_TASKS,

    /** The publishers sample: an offline-first list without paging. */
    PUBLISHERS,

    /** The web pages sample: a website and a page that talks to the app (ADR 0035). */
    WEB_PAGES,

    /** The reports sample: a flow of several screens over one draft (ADR 0044). */
    REPORTS,

    /** The reminders sample: a notification that opens its screen (ADR 0045). */
    REMINDERS,

    /** The private note sample: a screen only the phone's owner opens (ADR 0046). */
    PRIVATE_NOTE,
}