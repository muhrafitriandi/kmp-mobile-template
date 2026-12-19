package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

@Factory
class LoadMoreArticlesUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(): EmptyResult<ArticlesError> = repository.loadNextPage()
}