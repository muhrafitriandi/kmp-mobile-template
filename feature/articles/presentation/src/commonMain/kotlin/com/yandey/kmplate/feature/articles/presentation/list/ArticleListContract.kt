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

    /** Another page exists: something is listed and the end isn't reached (kmp-data-layer skill, "pagination" section). */
    val hasMore: Boolean get() = articles.isNotEmpty() && !endReached
}

sealed interface ArticleListUiEvent {
    data object Refresh : ArticleListUiEvent

    data object LoadMore : ArticleListUiEvent

    data class ArticleClicked(val id: Long) : ArticleListUiEvent

    data object SettingsClicked : ArticleListUiEvent
}

sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data object OpenSettings : ArticleListUiEffect

    data class ShowMessage(val message: UiText) : ArticleListUiEffect
}