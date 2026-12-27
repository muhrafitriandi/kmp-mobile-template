package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel

/**
 * [LoadState.Empty]: the server has no such article (removed, or a wrong deep link). [isRefreshing]: the article is being
 * loaded from the server; with nothing cached yet, the screen shows its skeleton (a cached one shows at once).
 */
internal data class ArticleDetailUiState(
    val article: LoadState<ArticleUiModel> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val picture: PictureDownload = PictureDownload.None,
) {
    /** The cache hasn't answered and nothing downloads: there is nothing to draw yet, for a moment. */
    val isReadingCache: Boolean get() = article == LoadState.Loading && !isRefreshing
}

/** The article's picture as a file on the device. */
internal sealed interface PictureDownload {
    data object None : PictureDownload

    /** [progress] is null until the server has said how large the file is. */
    data class Running(val progress: Float? = null) : PictureDownload

    data class Done(val file: LocalFile) : PictureDownload
}

internal sealed interface ArticleDetailUiEvent {
    data object Back : ArticleDetailUiEvent

    /** Loading failed with nothing cached: try again. */
    data object Retry : ArticleDetailUiEvent

    data object ReadOnSite : ArticleDetailUiEvent

    data object Share : ArticleDetailUiEvent

    /** Everything about the picture. */
    sealed interface Picture : ArticleDetailUiEvent

    data object DownloadPicture : Picture

    data object CancelDownload : Picture

    data object OpenPicture : Picture

    data object SharePicture : Picture
}

internal sealed interface ArticleDetailUiEffect {
    data object NavigateBack : ArticleDetailUiEffect
}