package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

/** [LoadState.Empty]: the article is not in the cache (removed by a refresh, or a stale deep link). */
internal data class ArticleDetailUiState(val article: LoadState<ArticleUiModel> = LoadState.Loading)

internal sealed interface ArticleDetailUiEvent {
    data object Back : ArticleDetailUiEvent

    data object ReadOnSite : ArticleDetailUiEvent
}

internal sealed interface ArticleDetailUiEffect {
    data object NavigateBack : ArticleDetailUiEffect

    data class OpenUrl(val url: String) : ArticleDetailUiEffect
}