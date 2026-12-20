package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** Opening an article: loads it from the server only when it isn't cached or is old. */
@Factory
class RefreshArticleUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(id: Long): EmptyResult<ArticlesError> = repository.refreshArticleIfStale(id)
}