package com.yandey.kmplate.feature.articles.presentation.list

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.paging.map
import com.yandey.kmplate.core.common.paging.mapItems
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.paging.bindPager
import com.yandey.kmplate.core.presentation.search.PagedSearch
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.GetArticlesUseCase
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
    getArticles: GetArticlesUseCase,
    searchArticles: SearchArticlesUseCase,
    messages: UserMessageController,
) : MviViewModel<ArticleListUiState, ArticleListUiEvent, ArticleListUiEffect>(ArticleListUiState()) {
    private val articles = bindPager(
        pager = getArticles().map { it.toUiModel() },
        toMessage = { it.toMessage() },
        onRefreshFailed = messages::post,
    ) { copy(articles = it) }

    // Results come from the server page by page; the cached feed stays as it is underneath.
    private val articleSearch = PagedSearch<Int, ArticleUiModel, ArticlesError>(
        scope = viewModelScope,
        firstKey = 0,
        state = { state.value.search },
        update = { change -> updateState { copy(search = change(search)) } },
        itemKey = { it.id },
        toMessage = { it.toMessage() },
    ) { query, offset -> searchArticles(query, offset).map { page -> page.mapItems { it.toUiModel() } } }

    override fun onEvent(event: ArticleListUiEvent) = when (event) {
        // Coming back hours later, the list may be stale: refresh it if so (a fresh list costs no request).
        ArticleListUiEvent.ScreenStarted -> articles.refreshIfStale()

        ArticleListUiEvent.Refresh -> articles.refresh()

        ArticleListUiEvent.LoadMore -> articles.loadMore()

        is ArticleListUiEvent.ArticleClicked -> sendEffect(ArticleListUiEffect.OpenArticle(event.id))

        is ArticleListUiEvent.SearchChanged -> articleSearch.onQueryChange(event.query)

        ArticleListUiEvent.SearchLoadMore -> articleSearch.loadMore()

        ArticleListUiEvent.RetrySearch -> articleSearch.retry()

        ArticleListUiEvent.MenuClicked -> updateState { copy(menuOpen = true) }

        ArticleListUiEvent.MenuDismissed -> updateState { copy(menuOpen = false) }

        ArticleListUiEvent.SettingsClicked -> openFromMenu(ArticleListUiEffect.OpenSettings)

        ArticleListUiEvent.OnlineListClicked -> openFromMenu(ArticleListUiEffect.OpenOnlineList)

        ArticleListUiEvent.FormSampleClicked -> openFromMenu(ArticleListUiEffect.OpenFormSample)

        ArticleListUiEvent.BackgroundTasksClicked -> openFromMenu(ArticleListUiEffect.OpenBackgroundTasks)

        ArticleListUiEvent.PublishersClicked -> openFromMenu(ArticleListUiEffect.OpenPublishers)
    }

    private fun openFromMenu(effect: ArticleListUiEffect) {
        updateState { copy(menuOpen = false) }
        sendEffect(effect)
    }
}