package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

/**
 * [LoadState.Empty]: the server has no such article (removed, or a wrong deep link). [isRefreshing]: the article is being
 * loaded from the server; with nothing cached yet, the screen shows its skeleton (a cached one shows at once).
 */
internal data class ArticleDetailUiState(
    val article: LoadState<ArticleUiModel> = LoadState.Loading,
    val isRefreshing: Boolean = false,
) {
    /** The cache hasn't answered and nothing downloads: there is nothing to draw yet, for a moment. */
    val isReadingCache: Boolean get() = article == LoadState.Loading && !isRefreshing
}

internal sealed interface ArticleDetailUiEvent {
    data object Back : ArticleDetailUiEvent

    /** Loading failed with nothing cached: try again. */
    data object Retry : ArticleDetailUiEvent

    data object ReadOnSite : ArticleDetailUiEvent

    data object Share : ArticleDetailUiEvent
}

internal sealed interface ArticleDetailUiEffect {
    data object NavigateBack : ArticleDetailUiEffect
}