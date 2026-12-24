package com.yandey.kmplate.feature.articles.data.background

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.toTaskOutcome
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/**
 * Runs [ArticleTasks.Refresh] through the repository's own refresh, so a background run and a pull-to-refresh share one
 * request (the pager's single flight), and a fresh list costs nothing. A network failure is retried; an API error isn't.
 */
@Factory
internal class ArticleRefreshHandler(private val repository: ArticleRepository) : BackgroundTaskHandler<NoPayload> {
    override val definition = ArticleTasks.Refresh

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = repository.pagedArticles().refreshIfStale().mapError { error ->
        when (error) {
            is ArticlesError.Data -> error.error

            // Only a single article's refresh finds none; the list's never does.
            ArticlesError.NotFound -> DataError.Network.NOT_FOUND
        }
    }.toTaskOutcome()
}