package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.cache.OfflineFirstItem
import com.yandey.kmplate.core.common.paging.OfflineFirstPager
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalDataSource
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalItemStore
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalPageStore
import com.yandey.kmplate.feature.articles.data.mapper.nextOffset
import com.yandey.kmplate.feature.articles.data.mapper.toDomain
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemoteDataSource
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemoteItemSource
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
 * Offline-first (kmp-data-layer skill, "Offline-first pagination" and "Offline-first single item" sections): Room is the
 * source of truth, the server only fills it. The [pager] and the [article] helper from `core:common` do the ordering,
 * single-flight refreshes and TTL; this class adds the articles' offset keys, its entities and its error type. An article
 * that isn't listed (a deep link past the first page) is fetched on its own and stored without a place in the list.
 * Search results come straight from the server and aren't stored: a search is a question, not data to keep.
 */
@Single // owns the pager and its lock: one instance
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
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
    private val article = OfflineFirstItem(
        remote = ArticleRemoteItemSource(remote),
        local = ArticleLocalItemStore(local),
        cacheTtl = CACHE_TTL,
        clock = clock,
    )

    override fun observeArticles(): Flow<List<Article>> = local.observeArticles().map { rows -> rows.map { it.toDomain() } }

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override fun observeEndReached(): Flow<Boolean> = pager.observeEndReached()

    override suspend fun refresh(): EmptyResult<ArticlesError> = pager.refresh().mapError(::toArticlesError)

    override suspend fun refreshIfStale(): EmptyResult<ArticlesError> = pager.refreshIfStale().mapError(::toArticlesError)

    override suspend fun loadNextPage(): EmptyResult<ArticlesError> = pager.loadNextPage().mapError(::toArticlesError)

    override suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError> = article.refreshIfStale(id).mapError { error ->
        if (error == DataError.Network.NOT_FOUND) ArticlesError.NotFound else toArticlesError(error)
    }

    override suspend fun loadArticlePage(offset: Int): Result<Page<Int, Article>, ArticlesError> = fetchUncached(offset, query = null)

    override suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> = fetchUncached(offset, query)

    private suspend fun fetchUncached(offset: Int, query: String?): Result<Page<Int, Article>, ArticlesError> = remote.fetchPage(offset = offset, limit = PAGE_SIZE, search = query)
        .map { page -> Page(items = page.results.map { it.toDomain() }, nextKey = page.nextOffset(offset)) }
        .mapError(::toArticlesError)

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}