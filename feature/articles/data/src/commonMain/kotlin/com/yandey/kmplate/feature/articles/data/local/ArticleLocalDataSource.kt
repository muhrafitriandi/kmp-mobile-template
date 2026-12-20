package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import kotlinx.coroutines.flow.Flow

internal interface ArticleLocalDataSource {
    fun observeArticles(): Flow<List<ArticleEntity>>

    fun observeArticle(id: Long): Flow<ArticleEntity?>

    fun observePageState(): Flow<ArticlePageStateEntity?>

    /** Null before the first successful refresh. */
    suspend fun pageState(): Result<ArticlePageStateEntity?, DataError.Local>

    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local>

    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local>

    /** When article [id] was last stored, in epoch millis; null when it isn't cached. */
    suspend fun storedAtMillis(id: Long): Result<Long?, DataError.Local>

    /** One article fetched on its own; a listed one keeps its place in the list. */
    suspend fun saveArticle(article: ArticleEntity): EmptyResult<DataError.Local>
}