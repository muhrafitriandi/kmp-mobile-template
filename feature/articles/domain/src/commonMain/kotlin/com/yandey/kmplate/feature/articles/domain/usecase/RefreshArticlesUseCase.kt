package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** A pull-to-refresh always reloads; opening the list ([onlyIfStale]) reloads only an old or empty cache. */
@Factory
class RefreshArticlesUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(onlyIfStale: Boolean = false): EmptyResult<ArticlesError> = if (onlyIfStale) repository.refreshIfStale() else repository.refresh()
}