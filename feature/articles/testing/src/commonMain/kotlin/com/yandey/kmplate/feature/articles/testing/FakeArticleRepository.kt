package com.yandey.kmplate.feature.articles.testing

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * In-memory [ArticleRepository]. Set [articles] / [endReached] to drive observers, [nextResult] to fail commands, and
 * [nextPage] to what a successful `loadNextPage` appends. [gate] (when set) holds every command until completed, so a test
 * can look at the in-between state. [server] holds articles that aren't cached: `refreshArticleIfStale` caches one
 * (like a deep link past the first page), and fails with [ArticlesError.NotFound] for an id in neither. Records every
 * command in [calls].
 */
class FakeArticleRepository(initial: List<Article> = emptyList()) : ArticleRepository {
    val articles = MutableStateFlow(initial)
    val endReached = MutableStateFlow(false)
    var nextResult: EmptyResult<ArticlesError> = Result.Success(Unit)
    var nextPage: List<Article> = emptyList()
    var gate: CompletableDeferred<Unit>? = null

    /** When set, every read of [articles] waits until it is completed: the cache answers after a fast staleness check. */
    var readGate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()
    val server = mutableListOf<Article>()
    private val fetched = MutableStateFlow<List<Article>>(emptyList())

    override fun observeArticles(): Flow<List<Article>> = flow {
        readGate?.await()
        emitAll(articles)
    }

    override fun observeArticle(id: Long): Flow<Article?> = combine(articles, fetched) { listed, single -> (listed + single).firstOrNull { it.id == id } }

    override fun observeEndReached(): Flow<Boolean> = endReached

    override suspend fun refresh() = command(REFRESH)

    override suspend fun refreshIfStale() = command(REFRESH_IF_STALE)

    override suspend fun loadNextPage() = command(LOAD_NEXT_PAGE).also { if (it is Result.Success) articles.value += nextPage }

    override suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError> {
        val result = command("$REFRESH_ARTICLE_IF_STALE $id")
        val cached = (articles.value + fetched.value).any { it.id == id }
        val found = server.firstOrNull { it.id == id }
        return when {
            result is Result.Failure || cached -> result
            found == null -> Result.Failure(ArticlesError.NotFound)
            else -> result.also { fetched.value += found }
        }
    }

    private suspend fun command(name: String): EmptyResult<ArticlesError> {
        calls += name
        gate?.await()
        return nextResult
    }

    companion object {
        const val REFRESH = "refresh"
        const val REFRESH_IF_STALE = "refreshIfStale"
        const val LOAD_NEXT_PAGE = "loadNextPage"
        const val REFRESH_ARTICLE_IF_STALE = "refreshArticleIfStale"
    }
}