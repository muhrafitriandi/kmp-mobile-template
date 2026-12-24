package com.yandey.kmplate.feature.articles.presentation.online

import com.yandey.kmplate.core.presentation.paging.OnlinePagingState
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

internal data class OnlineArticlesUiState(val articles: OnlinePagingState<ArticleUiModel> = OnlinePagingState())

internal sealed interface OnlineArticlesUiEvent {
    /** The user pulled the list down or tapped Retry. */
    data object Refresh : OnlineArticlesUiEvent

    /** The list scrolled near its end, or its footer's retry. */
    data object LoadMore : OnlineArticlesUiEvent

    data class ArticleClicked(val id: Long) : OnlineArticlesUiEvent

    data object BackClicked : OnlineArticlesUiEvent
}

internal sealed interface OnlineArticlesUiEffect {
    data class OpenArticle(val id: Long) : OnlineArticlesUiEffect

    data object GoBack : OnlineArticlesUiEffect
}