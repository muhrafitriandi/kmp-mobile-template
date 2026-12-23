package com.yandey.kmplate.feature.articles.presentation.list

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.paging.mapItems
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.search.PagedSearch
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.LoadMoreArticlesUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleFeedUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticlesUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.SearchArticlesUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.koin.core.annotation.KoinViewModel

/**
 * Shows the cached feed right away and refreshes it only when it is old (opening the list), or always (pull to refresh).
 * A failure with nothing cached fills the screen; with a cached list it is a message and the list stays. The search bar
 * runs a server search ([PagedSearch]) whose results replace the feed while something is typed.
 */
@KoinViewModel
internal class ArticleListViewModel(
    observeFeed: ObserveArticleFeedUseCase,
    private val refreshArticles: RefreshArticlesUseCase,
    private val loadMoreArticles: LoadMoreArticlesUseCase,
    searchArticles: SearchArticlesUseCase,
    private val messages: UserMessageController,
) : MviViewModel<ArticleListUiState, ArticleListUiEvent, ArticleListUiEffect>(ArticleListUiState()) {
    private val cachedFeed = collectIntoState(observeFeed()) { feed -> println("M4802 cache rows=${feed.articles.size}"); withFeed(feed.articles.map { it.toUiModel() }, feed.endReached) }

    // Results come from the server page by page; the cached feed stays as it is underneath.
    private val articleSearch = PagedSearch<Int, ArticleUiModel, ArticlesError>(
        scope = viewModelScope,
        firstKey = 0,
        state = { state.value.search },
        update = { change -> updateState { copy(search = change(search)) } },
        toMessage = { it.toMessage() },
    ) { query, offset -> searchArticles(query, offset).map { page -> page.mapItems { it.toUiModel() } } }

    init {
        println("M4802 viewModel")
        refresh(onlyIfStale = true)
    }

    override fun onEvent(event: ArticleListUiEvent) = when (event) {
        // Coming back hours later, the list may be stale: refresh it if so (a fresh list costs no request).
        ArticleListUiEvent.ScreenStarted -> refresh(onlyIfStale = true)

        ArticleListUiEvent.Refresh -> refresh(onlyIfStale = false)

        ArticleListUiEvent.LoadMore, ArticleListUiEvent.RetryLoadMore -> loadMore()

        is ArticleListUiEvent.ArticleClicked -> sendEffect(ArticleListUiEffect.OpenArticle(event.id))

        is ArticleListUiEvent.SearchChanged -> articleSearch.onQueryChange(event.query)

        ArticleListUiEvent.SearchLoadMore -> articleSearch.loadMore()

        ArticleListUiEvent.RetrySearch -> articleSearch.retry()

        ArticleListUiEvent.MenuClicked -> updateState { copy(menuOpen = true) }

        ArticleListUiEvent.MenuDismissed -> updateState { copy(menuOpen = false) }

        ArticleListUiEvent.SettingsClicked -> openFromMenu(ArticleListUiEffect.OpenSettings)

        ArticleListUiEvent.FormSampleClicked -> openFromMenu(ArticleListUiEffect.OpenFormSample)

        ArticleListUiEvent.BackgroundTasksClicked -> openFromMenu(ArticleListUiEffect.OpenBackgroundTasks)
    }

    private fun openFromMenu(effect: ArticleListUiEffect) {
        updateState { copy(menuOpen = false) }
        sendEffect(effect)
    }

    // A second Refresh or LoadMore while one runs is ignored (launchSingle); the flags only show progress.
    private fun refresh(onlyIfStale: Boolean) {
        launchSingle(Work.REFRESH, busy = { refreshing(it) }) {
            val result = refreshArticles(onlyIfStale)
            // "Nothing listed" is decided from what the refresh stored, not from the cache as it was before.
            cachedFeed.awaitLatest()
            result.onFailure { error ->
                if (state.value.articles is LoadState.Content) {
                    messages.post(error.toMessage())
                } else {
                    updateState { copy(articles = LoadState.Error(error.toMessage())) }
                }
            }
        }
    }

    private fun loadMore() {
        // A page loaded while a refresh replaces the list belongs to the old list: the next scroll asks again.
        if (isRunning(Work.REFRESH) || !state.value.hasMore) return
        launchSingle(Work.LOAD_MORE, busy = { copy(isLoadingMore = it) }) {
            updateState { copy(loadMoreError = null) }
            loadMoreArticles().onFailure { error -> updateState { copy(loadMoreError = error.toMessage()) } }
        }
    }

    private enum class Work { REFRESH, LOAD_MORE }
}