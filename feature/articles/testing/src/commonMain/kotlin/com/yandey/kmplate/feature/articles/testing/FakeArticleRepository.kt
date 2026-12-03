package com.yandey.kmplate.feature.articles.testing

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [ArticleRepository]. Set [articles] / [endReached] to drive observers, [nextResult] to fail commands, and
 * [nextPage] to what a successful `loadNextPage` appends. [gate] (when set) holds every command until completed, so a test
 * can look at the in-between state. Records every command in [calls].
 */
class FakeArticleRepository(initial: List<Article> = emptyList()) : ArticleRepository {
    val articles = MutableStateFlow(initial)
    val endReached = MutableStateFlow(false)
    var nextResult: EmptyResult<ArticlesError> = Result.Success(Unit)
    var nextPage: List<Article> = emptyList()
    var gate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    override fun observeArticles(): Flow<List<Article>> = articles

    override fun observeArticle(id: Long): Flow<Article?> = articles.map { list -> list.firstOrNull { it.id == id } }

    override fun observeEndReached(): Flow<Boolean> = endReached

    override suspend fun refresh() = command(REFRESH)

    override suspend fun refreshIfStale() = command(REFRESH_IF_STALE)

    override suspend fun loadNextPage() = command(LOAD_NEXT_PAGE).also { if (it is Result.Success) articles.value += nextPage }

    private suspend fun command(name: String): EmptyResult<ArticlesError> {
        calls += name
        gate?.await()
        return nextResult
    }

    companion object {
        const val REFRESH = "refresh"
        const val REFRESH_IF_STALE = "refreshIfStale"
        const val LOAD_NEXT_PAGE = "loadNextPage"
    }
}