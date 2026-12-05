package com.yandey.kmplate.feature.articles.data.repository

import com.yandey.kmplate.core.common.coroutines.SingleFlight
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.feature.articles.data.local.ArticleLocalDataSource
import com.yandey.kmplate.feature.articles.data.mapper.nextOffset
import com.yandey.kmplate.feature.articles.data.mapper.toDomain
import com.yandey.kmplate.feature.articles.data.mapper.toEntities
import com.yandey.kmplate.feature.articles.data.remote.ArticleRemoteDataSource
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Offline-first (kmp-data-layer skill, "Offline-first pagination" section): Room is the source of truth, the server only fills it. The page
 * state (next offset, last refresh) is written in the same transaction as the articles; the [mutex] runs refresh and
 * load-more one at a time, so a load-more can't append to a list a refresh is replacing. Concurrent [refresh] calls (two
 * screens, a double pull) share one request ([refreshFlight]).
 */
@Single // owns the Mutex: one instance
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    private val clock: Clock,
) : ArticleRepository {
    private val mutex = Mutex()
    private val refreshFlight = SingleFlight<Unit, EmptyResult<ArticlesError>>()

    override fun observeArticles(): Flow<List<Article>> = local.observeArticles().map { rows -> rows.map { it.toDomain() } }

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override fun observeEndReached(): Flow<Boolean> = local.observePageState().map { it != null && it.nextOffset == null }.distinctUntilChanged()

    override suspend fun refresh(): EmptyResult<ArticlesError> = refreshFlight.run(Unit) { mutex.withLock { loadFirstPage() } }

    override suspend fun refreshIfStale(): EmptyResult<ArticlesError> = mutex.withLock {
        val refreshedAt = local.pageState().getOrNull()?.refreshedAtMillis?.let(Instant::fromEpochMilliseconds)
        // A clock that went backwards (refreshedAt in the future) counts as stale too.
        val fresh = refreshedAt != null && clock.now() - refreshedAt in 0.minutes..<CACHE_TTL
        if (fresh) Result.Success(Unit) else loadFirstPage()
    }

    override suspend fun loadNextPage(): EmptyResult<ArticlesError> = mutex.withLock {
        val state = when (val read = local.pageState()) {
            is Result.Failure -> return@withLock Result.Failure(ArticlesError.Data(read.error))
            is Result.Success -> read.data ?: return@withLock loadFirstPage()
        }
        val offset = state.nextOffset ?: return@withLock Result.Success(Unit)
        remote.fetchPage(offset, PAGE_SIZE)
            .flatMap { page -> local.appendPage(page.toEntities(offset), state.copy(nextOffset = page.nextOffset(offset))) }
            .mapError(::toArticlesError)
    }

    private suspend fun loadFirstPage(): EmptyResult<ArticlesError> = remote.fetchPage(offset = 0, limit = PAGE_SIZE)
        .flatMap { page ->
            local.replaceAll(page.toEntities(0), ArticlePageStateEntity(nextOffset = page.nextOffset(0), refreshedAtMillis = clock.now().toEpochMilliseconds()))
        }
        .mapError(::toArticlesError)

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}