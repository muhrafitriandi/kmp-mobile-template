package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrElse
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.database.safeDbCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

/**
 * Stores the articles encrypted ([ArticleEncryption]). Callers pass and get plain articles; only what the DAO sees is
 * encrypted.
 *
 * An article whose key is lost counts as not stored: it isn't observed, and [pageState] and [storedAtMillis] say null, so
 * the usual refresh downloads it again. While the key can't be read right now, those two fail and nothing is replaced.
 */
@Factory
internal class ArticleLocalDataSourceImpl(
    private val dao: ArticleDao,
    cipher: DataCipher,
) : ArticleLocalDataSource {
    private val encryption = ArticleEncryption(cipher)

    override fun observeArticles(): Flow<List<ArticleEntity>> = dao.observeAll().map { rows -> rows.mapNotNull { encryption.decrypt(it).getOrNull() } }

    override fun observeArticle(id: Long): Flow<ArticleEntity?> = dao.observeById(id).map { row -> row?.let { encryption.decrypt(it).getOrNull() } }

    override fun observePageState() = dao.observePageState()

    override suspend fun pageState(): Result<ArticlePageStateEntity?, DataError.Local> = safeDbCall { dao.pageState() }.flatMap { state ->
        // A refresh replaces the whole list, so one key encrypted all of it: the first row speaks for the others.
        safeDbCall { dao.observeAll().first().firstOrNull() }.flatMap { first -> first.valueIfReadable(state) }
    }

    override suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) =
        encrypted(articles).flatMap { rows -> safeDbCall { dao.replaceAll(rows, state) } }

    override suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) =
        encrypted(articles).flatMap { rows -> safeDbCall { dao.appendPage(rows, state) } }

    override suspend fun storedAtMillis(id: Long): Result<Long?, DataError.Local> = safeDbCall { dao.articleById(id) }.flatMap { row -> row.valueIfReadable(row?.storedAtMillis) }

    override suspend fun saveArticle(article: ArticleEntity): EmptyResult<DataError.Local> = encryption.encrypt(article).flatMap { row -> safeDbCall { dao.upsertOne(row) } }

    private suspend fun encrypted(articles: List<ArticleEntity>): Result<List<ArticleEntity>, DataError.Local> =
        Result.Success(articles.map { article -> encryption.encrypt(article).getOrElse { return Result.Failure(it) } })

    /** [value] when this row can be decrypted (or there is none), null when its key is lost. */
    private suspend fun <T> ArticleEntity?.valueIfReadable(value: T?): Result<T?, DataError.Local> {
        val decrypted = this?.let { encryption.decrypt(it) } ?: return Result.Success(value)
        return when {
            decrypted is Result.Failure && decrypted.error == DataError.Local.NOT_FOUND -> Result.Success(null)
            else -> decrypted.map { value }
        }
    }
}