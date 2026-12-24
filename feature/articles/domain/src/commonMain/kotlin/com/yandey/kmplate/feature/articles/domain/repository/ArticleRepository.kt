package com.yandey.kmplate.feature.articles.domain.repository

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import kotlinx.coroutines.flow.Flow

/** Offline-first: observing reads the local cache and never fails; commands talk to the server and fill the cache. */
interface ArticleRepository {
    fun observeArticles(): Flow<List<Article>>

    /** Emits null while the article isn't cached (never loaded, or gone after a refresh): see [refreshArticleIfStale]. */
    fun observeArticle(id: Long): Flow<Article?>

    fun observeEndReached(): Flow<Boolean>

    /** Loads the first page again and replaces the cache. */
    suspend fun refresh(): EmptyResult<ArticlesError>

    /** [refresh], but only when the cache is empty or older than the repository's cache lifetime. */
    suspend fun refreshIfStale(): EmptyResult<ArticlesError>

    /** Appends the next page; does nothing once the end is reached. */
    suspend fun loadNextPage(): EmptyResult<ArticlesError>

    /**
     * Loads article [id] from the server when it isn't cached or is older than the cache lifetime, so a deep link to one
     * that was never listed works. [ArticlesError.NotFound] when the server has none; a cached copy stays either way.
     */
    suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError>

    /** The page of all articles that starts at [offset], straight from the server: [searchArticles] without a query. */
    suspend fun loadArticlePage(offset: Int): Result<Page<Int, Article>, ArticlesError>

    /**
     * The page of articles matching [query] that starts at [offset], straight from the server (nothing is cached). The page's
     * `nextKey` is the next page's offset, null on the last one.
     */
    suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError>
}