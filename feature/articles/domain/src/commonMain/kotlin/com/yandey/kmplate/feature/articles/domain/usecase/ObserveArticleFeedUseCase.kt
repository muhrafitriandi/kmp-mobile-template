package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.feature.articles.domain.model.ArticleFeed
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Factory

/** The list to show: an article without a title is never listed. */
@Factory
class ObserveArticleFeedUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Flow<ArticleFeed> = combine(repository.observeArticles(), repository.observeEndReached()) { articles, endReached ->
        ArticleFeed(articles.filter { it.title.isNotBlank() }, endReached)
    }.distinctUntilChanged()
}