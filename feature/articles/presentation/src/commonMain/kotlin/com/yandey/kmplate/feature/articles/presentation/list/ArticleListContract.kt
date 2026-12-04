package com.yandey.kmplate.feature.articles.presentation.list

import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

data class ArticleListUiState(
    val articles: List<ArticleUiModel> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val fullScreenError: UiText? = null,
) {
    val isInitialLoading: Boolean get() = isRefreshing && articles.isEmpty()
    val isEmpty: Boolean get() = !isRefreshing && articles.isEmpty() && fullScreenError == null

    /** LoadMore is ignored while refreshing or already loading, with nothing listed, and at the end (kmp-data-layer skill, "pagination" section). */
    val canLoadMore: Boolean get() = !isRefreshing && !isLoadingMore && articles.isNotEmpty() && !endReached
}

sealed interface ArticleListUiEvent {
    data object Refresh : ArticleListUiEvent

    data object LoadMore : ArticleListUiEvent

    data class ArticleClicked(val id: Long) : ArticleListUiEvent
}

sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data class ShowMessage(val message: UiText) : ArticleListUiEffect
}