package com.yandey.kmplate.feature.articles.domain.repository

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.Pager
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.Article
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import kotlinx.coroutines.flow.Flow

/** Offline-first: observing reads the local cache and never fails; commands talk to the server and fill the cache. */
interface ArticleRepository {
    /** The article list, page by page. Every caller gets the same pager, so a background refresh and the screen share one request. */
    fun pagedArticles(): Pager<Article, ArticlesError>

    /** The same list straight from the server, kept only in memory. A new pager for every caller: its pages go away with the screen. */
    fun onlineArticles(): Pager<Article, ArticlesError>

    /** Emits null while the article isn't cached (never loaded, or gone after a refresh): see [refreshArticleIfStale]. */
    fun observeArticle(id: Long): Flow<Article?>

    /**
     * Loads article [id] from the server when it isn't cached or is older than the cache lifetime, so a deep link to one
     * that was never listed works. [ArticlesError.NotFound] when the server has none; a cached copy stays either way.
     */
    suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError>

    /**
     * The page of articles matching [query] that starts at [offset], straight from the server (nothing is cached). The page's
     * `nextKey` is the next page's offset, null on the last one.
     */
    suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError>

    /** Downloads an article's picture, wherever it is hosted. Progress goes from 0 to 1; none when its size isn't known. */
    suspend fun downloadPicture(imageUrl: String, onProgress: (Float) -> Unit): Result<LocalFile, ArticlesError>
}