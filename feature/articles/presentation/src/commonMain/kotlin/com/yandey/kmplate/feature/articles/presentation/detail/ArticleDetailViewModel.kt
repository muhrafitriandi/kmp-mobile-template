package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.EmptyResult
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
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.domain.usecase.RefreshArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * Offline-first (kmp-presentation-mvi, "Offline-first items"): shows the cached article at once and follows the cache, and
 * asks the server only when the article isn't cached or is old, so a deep link to one that was never listed works. With
 * nothing cached, a failure fills the screen (none on the server: not found); over a shown article it is a message. Opening
 * the article on its site and sharing it hand the user to another app through [ExternalActions]; a refusal is a message.
 */
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam private val articleId: Long,
    observeArticle: ObserveArticleUseCase,
    private val refreshArticle: RefreshArticleUseCase,
    private val externalActions: ExternalActions,
    private val messages: UserMessageController,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    private val cachedArticle = collectIntoState(observeArticle(articleId).map { it?.toUiModel() }) { copy(article = article.withLocalValue(it)) }

    init {
        // The cache answers first: a cached article shows at once, and only a missing one shows the skeleton.
        viewModelScope.launch {
            cachedArticle.awaitFirstValue()
            refresh()
        }
    }

    override fun onEvent(event: ArticleDetailUiEvent) = when (event) {
        ArticleDetailUiEvent.Back -> sendEffect(ArticleDetailUiEffect.NavigateBack)
        ArticleDetailUiEvent.Retry -> refresh()
        ArticleDetailUiEvent.ReadOnSite -> withArticle { externalActions.openUrl(it.url) }
        ArticleDetailUiEvent.Share -> withArticle { externalActions.shareText(text = "${it.title}\n${it.url}", subject = it.title) }
    }

    private fun refresh() {
        launchSingle(Work.REFRESH, busy = { copy(isRefreshing = it) }) {
            updateState { copy(article = article.withRefresh(busy = true)) }
            val result = refreshArticle(articleId)
            // The stored article is in the state before the skeleton goes: no blank screen in between.
            cachedArticle.awaitLatest()
            result.onFailure { error ->
                when {
                    state.value.article is LoadState.Content -> messages.post(error.toMessage())
                    error == ArticlesError.NotFound -> updateState { copy(article = LoadState.Empty) }
                    else -> updateState { copy(article = LoadState.Error(error.toMessage())) }
                }
            }
        }
    }

    // Both actions need the article: before it loads (or once it's gone) their buttons aren't shown, so nothing happens.
    private fun withArticle(action: (ArticleUiModel) -> EmptyResult<ExternalActionError>) {
        val article = state.value.article.contentOrNull() ?: return
        action(article).onFailure { messages.post(it.toMessage()) }
    }

    private enum class Work { REFRESH }
}