package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.asLoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import com.yandey.kmplate.feature.articles.presentation.mapper.toMessage
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * Reads the cached article only: the detail works offline, and follows a refresh that changes or removes it. Opening the
 * article on its site and sharing it hand the user to another app through [ExternalActions]; a refusal is a message.
 */
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam articleId: Long,
    repository: ArticleRepository,
    private val externalActions: ExternalActions,
    private val messages: UserMessageController,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    init {
        collectIntoState(repository.observeArticle(articleId).map { it?.toUiModel() }.asLoadState()) { copy(article = it) }
    }

    override fun onEvent(event: ArticleDetailUiEvent) = when (event) {
        ArticleDetailUiEvent.Back -> sendEffect(ArticleDetailUiEffect.NavigateBack)
        ArticleDetailUiEvent.ReadOnSite -> withArticle { externalActions.openUrl(it.url) }
        ArticleDetailUiEvent.Share -> withArticle { externalActions.shareText(text = "${it.title}\n${it.url}", subject = it.title) }
    }

    // Both actions need the article: before it loads (or once it's gone) their buttons aren't shown, so nothing happens.
    private fun withArticle(action: (ArticleUiModel) -> EmptyResult<ExternalActionError>) {
        val article = state.value.article.contentOrNull() ?: return
        action(article).onFailure { messages.post(UserMessage(it.toMessage())) }
    }
}