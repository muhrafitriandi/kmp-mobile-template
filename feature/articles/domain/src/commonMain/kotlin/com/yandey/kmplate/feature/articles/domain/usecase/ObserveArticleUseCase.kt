package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveArticleUseCase(private val repository: ArticleRepository) {
    operator fun invoke(id: Long): Flow<Article?> = repository.observeArticle(id)
}