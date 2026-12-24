package com.yandey.kmplate.feature.articles.presentation.online

import com.yandey.kmplate.core.common.paging.map
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.paging.bindPager
import com.yandey.kmplate.feature.articles.domain.usecase.GetOnlineArticlesUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import org.koin.core.annotation.KoinViewModel

/**
 * The articles straight from the server: the pages live as long as this ViewModel. The paging is the same line as in the
 * stored list's ViewModel; only the repository knows that nothing is stored.
 */
@KoinViewModel
internal class OnlineArticlesViewModel(
    getArticles: GetOnlineArticlesUseCase,
    messages: UserMessageController,
) : MviViewModel<OnlineArticlesUiState, OnlineArticlesUiEvent, OnlineArticlesUiEffect>(OnlineArticlesUiState()) {
    private val articles = bindPager(
        pager = getArticles().map { it.toUiModel() },
        toMessage = { it.toMessage() },
        onRefreshFailed = messages::post,
    ) { copy(articles = it) }

    override fun onEvent(event: OnlineArticlesUiEvent) = when (event) {
        OnlineArticlesUiEvent.Refresh -> articles.refresh()
        OnlineArticlesUiEvent.LoadMore -> articles.loadMore()
        is OnlineArticlesUiEvent.ArticleClicked -> sendEffect(OnlineArticlesUiEffect.OpenArticle(event.id))
        OnlineArticlesUiEvent.BackClicked -> sendEffect(OnlineArticlesUiEffect.GoBack)
    }
}