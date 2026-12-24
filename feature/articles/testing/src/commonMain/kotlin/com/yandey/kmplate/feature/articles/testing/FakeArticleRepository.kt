package com.yandey.kmplate.feature.articles.testing

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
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
import kotlinx.coroutines.flow.withIndex

/**
 * In-memory [ArticleRepository]. Set [articles] / [endReached] to drive observers, [nextResult] to fail commands, and
 * [nextPage] to what a successful `loadNextPage` appends. [gate] (when set) holds every command until completed, so a test
 * can look at the in-between state. [server] holds articles that aren't cached: `refreshArticleIfStale` caches one
 * (like a deep link past the first page), and fails with [ArticlesError.NotFound] for an id in neither. `searchArticles`
 * (and `loadArticlePage`, without a query) pages the cached and [server] articles whose title contains the query, [searchPageSize] at a time. Records every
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

    /**
     * When set, a running observer hears of a change only once it is completed, as with Room, which tells its observers
     * about a write after the write has returned. A new observer reads the current value at once.
     */
    var changeGate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()
    val server = mutableListOf<Article>()
    var searchPageSize = 20
    private val fetched = MutableStateFlow<List<Article>>(emptyList())

    override fun observeArticles(): Flow<List<Article>> = flow {
        readGate?.await()
        emitAll(articles.withLateChanges())
    }

    override fun observeArticle(id: Long): Flow<Article?> = combine(articles, fetched) { listed, single -> (listed + single).firstOrNull { it.id == id } }.withLateChanges()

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

    override suspend fun loadArticlePage(offset: Int): Result<Page<Int, Article>, ArticlesError> =
        command("$LOAD_ARTICLE_PAGE $offset").map { (articles.value + server).page(offset, searchPageSize) }

    override suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> =
        command("$SEARCH_ARTICLES $query $offset").map { (articles.value + server).filter { it.title.contains(query, ignoreCase = true) }.page(offset, searchPageSize) }

    private suspend fun command(name: String): EmptyResult<ArticlesError> {
        calls += name
        gate?.await()
        return nextResult
    }

    private fun <T> Flow<T>.withLateChanges(): Flow<T> = withIndex().map { (index, value) ->
        if (index > 0) changeGate?.await()
        value
    }

    companion object {
        const val REFRESH = "refresh"
        const val REFRESH_IF_STALE = "refreshIfStale"
        const val LOAD_NEXT_PAGE = "loadNextPage"
        const val REFRESH_ARTICLE_IF_STALE = "refreshArticleIfStale"
        const val SEARCH_ARTICLES = "searchArticles"
        const val LOAD_ARTICLE_PAGE = "loadArticlePage"
    }
}

private fun List<Article>.page(offset: Int, size: Int): Page<Int, Article> = Page(drop(offset).take(size), nextKey = (offset + size).takeIf { it < this.size })