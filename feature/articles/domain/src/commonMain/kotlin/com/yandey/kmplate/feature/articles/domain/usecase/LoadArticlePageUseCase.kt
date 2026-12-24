package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** One page of the articles, straight from the server; the first is at offset 0. An article without a title is never listed. */
@Factory
class LoadArticlePageUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(offset: Int): Result<Page<Int, Article>, ArticlesError> =
        repository.loadArticlePage(offset).map { page -> page.copy(items = page.items.filter { it.title.isNotBlank() }) }
}