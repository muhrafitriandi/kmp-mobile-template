package com.yandey.kmplate.feature.articles.presentation.detail

import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.asLoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** Reads the cached article only: the detail works offline, and follows a refresh that changes or removes it. */
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam articleId: Long,
    observeArticle: ObserveArticleUseCase,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    init {
        collectIntoState(observeArticle(articleId).map { it?.toUiModel() }.asLoadState()) { copy(article = it) }
    }

    override fun onEvent(event: ArticleDetailUiEvent) = when (event) {
        ArticleDetailUiEvent.Back -> sendEffect(ArticleDetailUiEffect.NavigateBack)
        ArticleDetailUiEvent.ReadOnSite -> state.value.article.contentOrNull()?.let { sendEffect(ArticleDetailUiEffect.OpenUrl(it.url)) } ?: Unit
    }
}