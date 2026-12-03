package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.articles.domain.usecase.ObserveArticleUseCase
import com.yandey.kmplate.feature.articles.presentation.mapper.toUiModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** Reads the cached article only: the detail works offline, and follows a refresh that changes or removes it. */
@KoinViewModel
class ArticleDetailViewModel(
    @InjectedParam articleId: Long,
    observeArticle: ObserveArticleUseCase,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    init {
        observeArticle(articleId)
            .onEach { article -> updateState { copy(article = article?.toUiModel(), isLoading = false) } }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: ArticleDetailUiEvent) = when (event) {
        ArticleDetailUiEvent.Back -> sendEffect(ArticleDetailUiEffect.NavigateBack)
        ArticleDetailUiEvent.ReadOnSite -> state.value.article?.let { sendEffect(ArticleDetailUiEffect.OpenUrl(it.url)) } ?: Unit
    }
}