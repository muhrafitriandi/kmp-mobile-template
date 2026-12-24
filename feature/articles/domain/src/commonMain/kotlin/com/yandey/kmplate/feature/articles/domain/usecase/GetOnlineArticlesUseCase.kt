package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.paging.filter
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** [GetArticlesUseCase] without storage: an article without a title is never listed. */
@Factory
class GetOnlineArticlesUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Pager<Article, ArticlesError> = repository.onlineArticles().filter { it.title.isNotBlank() }
}