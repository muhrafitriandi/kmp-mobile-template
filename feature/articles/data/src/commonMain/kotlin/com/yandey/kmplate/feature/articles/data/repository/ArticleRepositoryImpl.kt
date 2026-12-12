package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.paging.OfflineFirstPager
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalDataSource
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalPageStore
import com.yandey.kmplate.feature.articles.data.mapper.toDomain
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemoteDataSource
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemotePageSource
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * Offline-first (kmp-data-layer skill, "Offline-first pagination" section): Room is the source of truth, the server only
 * fills it. The [pager] from `core:common` does the ordering, single-flight refresh and TTL; this class adds the articles'
 * offset keys, its entities and its error type.
 */
@Single // owns the pager and its lock: one instance
internal class ArticleRepositoryImpl(
    remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    clock: Clock,
) : ArticleRepository {
    private val pager = OfflineFirstPager(
        remote = ArticleRemotePageSource(remote),
        local = ArticleLocalPageStore(local),
        firstKey = 0,
        pageSize = PAGE_SIZE,
        cacheTtl = CACHE_TTL,
        clock = clock,
    )

    override fun observeArticles(): Flow<List<Article>> = local.observeArticles().map { rows -> rows.map { it.toDomain() } }

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override fun observeEndReached(): Flow<Boolean> = pager.observeEndReached()

    override suspend fun refresh(): EmptyResult<ArticlesError> = pager.refresh().mapError(::toArticlesError)

    override suspend fun refreshIfStale(): EmptyResult<ArticlesError> = pager.refreshIfStale().mapError(::toArticlesError)

    override suspend fun loadNextPage(): EmptyResult<ArticlesError> = pager.loadNextPage().mapError(::toArticlesError)

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}