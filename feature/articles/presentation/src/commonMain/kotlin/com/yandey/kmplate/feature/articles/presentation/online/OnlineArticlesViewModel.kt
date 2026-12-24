package com.yandey.kmplate.feature.articles.presentation.online

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.paging.mapItems
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.paging.OnlinePager
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.LoadArticlePageUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.koin.core.annotation.KoinViewModel

/** The articles without a cache: this ViewModel holds the loaded pages, and they go away with it. */
@KoinViewModel
internal class OnlineArticlesViewModel(
    loadPage: LoadArticlePageUseCase,
    messages: UserMessageController,
) : MviViewModel<OnlineArticlesUiState, OnlineArticlesUiEvent, OnlineArticlesUiEffect>(OnlineArticlesUiState()) {
    private val pager = OnlinePager<Int, ArticleUiModel, ArticlesError>(
        scope = viewModelScope,
        firstKey = 0,
        state = { state.value.articles },
        update = { change -> updateState { copy(articles = change(articles)) } },
        itemKey = { it.id },
        toMessage = { it.toMessage() },
        onRefreshFailed = { messages.post(it) },
    ) { offset -> loadPage(offset).map { page -> page.mapItems { it.toUiModel() } } }

    init {
        pager.refresh()
    }

    override fun onEvent(event: OnlineArticlesUiEvent) = when (event) {
        OnlineArticlesUiEvent.Refresh -> pager.refresh()
        OnlineArticlesUiEvent.LoadMore -> pager.loadMore()
        is OnlineArticlesUiEvent.ArticleClicked -> sendEffect(OnlineArticlesUiEffect.OpenArticle(event.id))
        OnlineArticlesUiEvent.BackClicked -> sendEffect(OnlineArticlesUiEffect.GoBack)
    }
}