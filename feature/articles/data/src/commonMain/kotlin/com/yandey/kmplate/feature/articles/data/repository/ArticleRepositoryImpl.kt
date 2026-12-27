package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.cache.OfflineFirstItem
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.paging.map
import com.yandey.kmplate.core.common.paging.mapError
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
 * Offline-first (kmp-data-layer skill, "Paging" and "Offline-first single item" sections): Room is the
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
    private val pager = Pager.offlineFirst(
        remote = ArticleRemotePageSource(remote, PAGE_SIZE),
        local = ArticleLocalPageStore(local),
        firstKey = 0,
        cacheTtl = CACHE_TTL,
        clock = clock,
    ).map { it.toDomain() }.mapError(::toArticlesError)
    private val article = OfflineFirstItem(
        remote = ArticleRemoteItemSource(remote),
        local = ArticleLocalItemStore(local),
        cacheTtl = CACHE_TTL,
        clock = clock,
    )

    override fun pagedArticles(): Pager<Article, ArticlesError> = pager

    override fun onlineArticles(): Pager<Article, ArticlesError> = Pager.online(firstKey = 0, itemKey = Article::id) { offset ->
        fetchPage(offset)
    }.mapError(::toArticlesError)

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError> = article.refreshIfStale(id).mapError { error ->
        if (error == DataError.Network.NOT_FOUND) ArticlesError.NotFound else toArticlesError(error)
    }

    override suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> = fetchPage(offset, query).mapError(::toArticlesError)

    override suspend fun downloadPicture(imageUrl: String, onProgress: (Float) -> Unit): Result<LocalFile, ArticlesError> =
        remote.downloadPicture(imageUrl, onProgress).mapError(::toArticlesError)

    /** One page that isn't stored: the online list's and the search's. */
    private suspend fun fetchPage(offset: Int, query: String? = null): Result<Page<Int, Article>, DataError.Remote> =
        remote.fetchPage(offset = offset, limit = PAGE_SIZE, search = query)
            .map { page -> Page(items = page.results.map { it.toDomain() }, nextKey = page.nextOffset(offset)) }

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}