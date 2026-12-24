package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrElse
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.database.EncryptedValue
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.database.safeDbCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

/**
 * Stores what the articles say encrypted. An article whose key is lost counts as not stored: it isn't observed, and
 * [pageState] and [storedAtMillis] say null, so the usual refresh downloads it again.
 */
@Factory
internal class ArticleLocalDataSourceImpl(
    private val dao: ArticleDao,
    cipher: DataCipher,
) : ArticleLocalDataSource {
    private val contents = EncryptedValue("cached_articles.content", ArticleContent.serializer(), cipher)

    override fun observeArticles(): Flow<List<StoredArticle>> = dao.observeAll().map { rows -> rows.mapNotNull { it.read().getOrNull() } }

    override fun observeArticle(id: Long): Flow<StoredArticle?> = dao.observeById(id).map { it?.read()?.getOrNull() }

    override fun observePageState() = dao.observePageState()

    override suspend fun pageState(): Result<ArticlePageStateEntity?, DataError.Local> = safeDbCall { dao.pageState() }.flatMap { state ->
        // A refresh replaces the whole list, so one key encrypted all of it: the first row speaks for the others.
        safeDbCall { dao.observeAll().first().firstOrNull() }.flatMap { first ->
            first?.read()?.map { article -> state.takeIf { article != null } } ?: Result.Success(state)
        }
    }

    override suspend fun replaceAll(articles: List<StoredArticle>, state: ArticlePageStateEntity) = articles.toRows().flatMap { rows -> safeDbCall { dao.replaceAll(rows, state) } }

    override suspend fun appendPage(articles: List<StoredArticle>, state: ArticlePageStateEntity) = articles.toRows().flatMap { rows -> safeDbCall { dao.appendPage(rows, state) } }

    override suspend fun storedAtMillis(id: Long): Result<Long?, DataError.Local> =
        safeDbCall { dao.articleById(id) }.flatMap { row -> row?.read()?.map { it?.storedAtMillis } ?: Result.Success(null) }

    override suspend fun saveArticle(article: StoredArticle): EmptyResult<DataError.Local> = article.toRow().flatMap { row -> safeDbCall { dao.upsertOne(row) } }

    /** Null when the content is lost. */
    private suspend fun ArticleEntity.read(): Result<StoredArticle?, DataError.Local> =
        contents.decrypt(content).map { plain -> plain?.let { StoredArticle(id, it, publishedAtMillis, position, storedAtMillis) } }

    private suspend fun StoredArticle.toRow(): Result<ArticleEntity, DataError.Local> =
        contents.encrypt(content).map { encrypted -> ArticleEntity(id, encrypted, publishedAtMillis, position, storedAtMillis) }

    private suspend fun List<StoredArticle>.toRows(): Result<List<ArticleEntity>, DataError.Local> =
        Result.Success(map { article -> article.toRow().getOrElse { return Result.Failure(it) } })
}