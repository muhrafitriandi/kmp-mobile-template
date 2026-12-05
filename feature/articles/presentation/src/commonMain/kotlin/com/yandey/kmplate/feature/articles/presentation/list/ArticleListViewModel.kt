package com.yandey.kmplate.feature.articles.presentation.list

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.articles.domain.usecase.LoadMoreArticlesUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleFeedUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticlesUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.KoinViewModel

/**
 * Shows the cached feed right away and refreshes it only when it is old (opening the list), or always (pull to refresh).
 * A failure with nothing cached fills the screen; with a cached list it is a message and the list stays.
 */
@KoinViewModel
class ArticleListViewModel(
    observeFeed: ObserveArticleFeedUseCase,
    private val refreshArticles: RefreshArticlesUseCase,
    private val loadMoreArticles: LoadMoreArticlesUseCase,
) : MviViewModel<ArticleListUiState, ArticleListUiEvent, ArticleListUiEffect>(ArticleListUiState()) {
    init {
        observeFeed()
            .onEach { feed ->
                updateState {
                    // Articles arriving (e.g. the cache, after a fast failure) replace a full-screen error.
                    copy(
                        articles = feed.articles.map { it.toUiModel() },
                        endReached = feed.endReached,
                        fullScreenError = fullScreenError.takeIf { feed.articles.isEmpty() },
                    )
                }
            }.launchIn(viewModelScope)
        refresh(onlyIfStale = true)
    }

    override fun onEvent(event: ArticleListUiEvent) = when (event) {
        ArticleListUiEvent.Refresh -> refresh(onlyIfStale = false)
        ArticleListUiEvent.LoadMore -> loadMore()
        is ArticleListUiEvent.ArticleClicked -> sendEffect(ArticleListUiEffect.OpenArticle(event.id))
        ArticleListUiEvent.SettingsClicked -> sendEffect(ArticleListUiEffect.OpenSettings)
    }

    // A second Refresh or LoadMore while one runs is ignored (launchSingle); the flags only show progress.
    private fun refresh(onlyIfStale: Boolean) {
        launchSingle(Work.REFRESH) {
            updateState { copy(isRefreshing = true, fullScreenError = null) }
            try {
                refreshArticles(onlyIfStale).onFailure { error ->
                    if (state.value.articles.isEmpty()) {
                        updateState { copy(fullScreenError = error.toMessage()) }
                    } else {
                        sendEffect(ArticleListUiEffect.ShowMessage(error.toMessage()))
                    }
                }
            } finally {
                // Also on cancellation, or the spinner would stay.
                updateState { copy(isRefreshing = false) }
            }
        }
    }

    private fun loadMore() {
        // A page loaded while a refresh replaces the list belongs to the old list: the next scroll asks again.
        if (isRunning(Work.REFRESH) || !state.value.hasMore) return
        launchSingle(Work.LOAD_MORE) {
            updateState { copy(isLoadingMore = true) }
            try {
                loadMoreArticles().onFailure { sendEffect(ArticleListUiEffect.ShowMessage(it.toMessage())) }
            } finally {
                updateState { copy(isLoadingMore = false) }
            }
        }
    }

    private enum class Work { REFRESH, LOAD_MORE }
}