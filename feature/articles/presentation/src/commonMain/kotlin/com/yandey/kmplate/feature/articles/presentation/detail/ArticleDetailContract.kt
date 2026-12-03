package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

data class ArticleDetailUiState(
    val article: ArticleUiModel? = null,
    val isLoading: Boolean = true,
) {
    val notFound: Boolean get() = !isLoading && article == null
}

sealed interface ArticleDetailUiEvent {
    data object Back : ArticleDetailUiEvent

    data object ReadOnSite : ArticleDetailUiEvent
}

sealed interface ArticleDetailUiEffect {
    data object NavigateBack : ArticleDetailUiEffect

    data class OpenUrl(val url: String) : ArticleDetailUiEffect
}