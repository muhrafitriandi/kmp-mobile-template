package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.state.withLocalValue
import com.yandey.kmplate.core.presentation.state.withRefresh
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.usecase.DownloadArticlePictureUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * Offline-first (kmp-presentation-mvi, "Offline-first items"): shows the cached article at once and follows the cache, and
 * asks the server only when the article isn't cached or is old, so a deep link to one that was never listed works. With
 * nothing cached, a failure fills the screen (none on the server: not found); over a shown article it is a message. Opening
 * the article on its site and sharing it hand the user to another app through [ExternalActions]; a refusal is a message. The picture
 * downloads while the screen is open; leaving it stops the download (ADR 0043).
 */
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam private val articleId: Long,
    observeArticle: ObserveArticleUseCase,
    private val refreshArticle: RefreshArticleUseCase,
    private val downloadPicture: DownloadArticlePictureUseCase,
    private val externalActions: ExternalActions,
    private val messages: UserMessageController,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    private val cachedArticle = collectIntoState(observeArticle(articleId).map { it?.toUiModel() }) { copy(article = article.withLocalValue(it)) }

    init {
        refresh()
    }

    override fun onEvent(event: ArticleDetailUiEvent) = when (event) {
        ArticleDetailUiEvent.Back -> sendEffect(ArticleDetailUiEffect.NavigateBack)
        ArticleDetailUiEvent.Retry -> refresh()
        ArticleDetailUiEvent.ReadOnSite -> withArticle { externalActions.openUrl(it.url) }
        ArticleDetailUiEvent.Share -> withArticle { externalActions.shareText(text = "${it.title}\n${it.url}", subject = it.title) }
        is ArticleDetailUiEvent.Picture -> onPictureEvent(event)
    }

    private fun onPictureEvent(event: ArticleDetailUiEvent.Picture) = when (event) {
        ArticleDetailUiEvent.DownloadPicture -> download()
        ArticleDetailUiEvent.CancelDownload -> cancelDownload()
        ArticleDetailUiEvent.OpenPicture -> withPicture(externalActions::openFile)
        ArticleDetailUiEvent.SharePicture -> withPicture(externalActions::shareFile)
    }

    private fun refresh() {
        launchRefresh(
            key = Work.REFRESH,
            observation = cachedArticle,
            busy = { copy(isRefreshing = it, article = article.withRefresh(it)) },
            refresh = { refreshArticle(articleId) },
        ) { error ->
            when {
                state.value.article is LoadState.Content -> messages.post(error.toMessage())
                error == ArticlesError.NotFound -> updateState { copy(article = LoadState.Empty) }
                else -> updateState { copy(article = LoadState.Error(error.toMessage())) }
            }
        }
    }

    // Both actions need the article: before it loads (or once it's gone) their buttons aren't shown, so nothing happens.
    private fun withArticle(action: (ArticleUiModel) -> EmptyResult<ExternalActionError>) {
        val article = state.value.article.contentOrNull() ?: return
        action(article).onFailure { messages.post(it.toMessage()) }
    }

    private fun download() {
        val url = state.value.article.contentOrNull()?.imageUrl ?: return
        launchLatest(Work.PICTURE) {
            updateState { copy(picture = PictureDownload.Running()) }
            downloadPicture(url, ::showProgress).fold(
                onSuccess = { file -> updateState { copy(picture = PictureDownload.Done(file)) } },
                onFailure = { error ->
                    updateState { copy(picture = PictureDownload.None) }
                    messages.post(error.toMessage())
                },
            )
        }
    }

    private fun cancelDownload() {
        launchLatest(Work.PICTURE) { updateState { copy(picture = PictureDownload.None) } }
    }

    // Progress can still arrive from a download that was just cancelled.
    private fun showProgress(progress: Float) = updateState { if (picture is PictureDownload.Running) copy(picture = PictureDownload.Running(progress)) else this }

    /** A file the system has deleted meanwhile can be downloaded again. */
    private fun withPicture(action: suspend (LocalFile) -> EmptyResult<ExternalActionError>) {
        val file = (state.value.picture as? PictureDownload.Done)?.file ?: return
        launchSingle(Work.PICTURE) {
            action(file).onFailure { error ->
                if (error == ExternalActionError.FileGone) updateState { copy(picture = PictureDownload.None) }
                messages.post(error.toMessage())
            }
        }
    }

    private enum class Work { REFRESH, PICTURE }
}