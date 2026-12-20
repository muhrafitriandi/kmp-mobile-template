package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** One page of the articles that match a query; the first page is at offset 0. */
@Factory
class SearchArticlesUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> = repository.searchArticles(query, offset)
}