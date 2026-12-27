package com.yandey.kmplate.feature.articles.testing

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.PagedData
import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.paging.mapError
import com.yandey.kmplate.core.common.result.DataError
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
 * pages the cached and [server] articles whose title contains the query, [searchPageSize] at a time. Records every
 * command in [calls].
 *
 * `onlineArticles` is a real online pager over [server], [searchPageSize] at a time; [onlineFailure] makes its loads fail.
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
    var onlineFailure: DataError.Remote? = null

    /** What a download reports before it ends. */
    var pictureProgress = listOf(0.5f)
    private val fetched = MutableStateFlow<List<Article>>(emptyList())

    private val pager = object : Pager<Article, ArticlesError> {
        override val data: Flow<PagedData<Article>> = flow {
            readGate?.await()
            emitAll(combine(articles, endReached, ::PagedData).withLateChanges())
        }

        override suspend fun refresh() = command(REFRESH)

        override suspend fun refreshIfStale() = command(REFRESH_IF_STALE)

        override suspend fun loadNextPage() = command(LOAD_NEXT_PAGE).also { if (it is Result.Success) articles.value += nextPage }
    }

    override fun pagedArticles(): Pager<Article, ArticlesError> = pager

    override fun onlineArticles(): Pager<Article, ArticlesError> = Pager.online(firstKey = 0, itemKey = Article::id) { offset ->
        calls += "$LOAD_ONLINE_PAGE $offset"
        gate?.await()
        onlineFailure?.let { Result.Failure(it) } ?: Result.Success(server.page(offset))
    }.mapError { ArticlesError.Data(it) }

    override fun observeArticle(id: Long): Flow<Article?> = combine(articles, fetched) { listed, single -> (listed + single).firstOrNull { it.id == id } }.withLateChanges()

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

    override suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> {
        val result = command("$SEARCH_ARTICLES $query $offset")
        if (result is Result.Failure) return result
        val matching = (articles.value + server).filter { it.title.contains(query, ignoreCase = true) }
        return Result.Success(matching.page(offset))
    }

    override suspend fun downloadPicture(imageUrl: String, onProgress: (Float) -> Unit): Result<LocalFile, ArticlesError> {
        pictureProgress.forEach(onProgress)
        val file = LocalFile("/downloads/1", imageUrl.substringAfterLast('/'), "image/jpeg", sizeBytes = 1_800_000)
        return command("$DOWNLOAD_PICTURE $imageUrl").map { file }
    }

    private fun List<Article>.page(offset: Int): Page<Int, Article> = Page(drop(offset).take(searchPageSize), nextKey = (offset + searchPageSize).takeIf { it < size })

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
        const val LOAD_ONLINE_PAGE = "loadOnlinePage"
        const val REFRESH_ARTICLE_IF_STALE = "refreshArticleIfStale"
        const val SEARCH_ARTICLES = "searchArticles"
        const val DOWNLOAD_PICTURE = "downloadPicture"
    }
}