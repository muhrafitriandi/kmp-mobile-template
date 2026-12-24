package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.database.EncryptedColumn
import com.yandey.kmplate.core.database.articles.ArticleEntity

/**
 * Encrypts what an article says in its row (ADR 0030): title, summary, image, site and link. The id, the position and the
 * dates stay plain, because the queries and the cache lifetime use them.
 */
internal class ArticleEncryption(cipher: DataCipher) {
    private val titles = EncryptedColumn("articles.title", cipher)
    private val summaries = EncryptedColumn("articles.summary", cipher)
    private val imageUrls = EncryptedColumn("articles.image_url", cipher)
    private val siteNames = EncryptedColumn("articles.site_name", cipher)
    private val urls = EncryptedColumn("articles.url", cipher)

    /** The row to store for [article]. */
    suspend fun encrypt(article: ArticleEntity): Result<ArticleEntity, DataError.Local> = article.mapTexts { encrypt(it) }

    /** The article in a stored [row]. `Failure(NOT_FOUND)`: its key is gone, so it has to be downloaded again. */
    suspend fun decrypt(row: ArticleEntity): Result<ArticleEntity, DataError.Local> = row.mapTexts { decrypt(it) }

    private suspend fun ArticleEntity.mapTexts(change: suspend EncryptedColumn.(String) -> Result<String, DataError.Local>): Result<ArticleEntity, DataError.Local> =
        titles.change(title).map { copy(title = it) }
            .flatMap { row -> summaries.change(row.summary).map { row.copy(summary = it) } }
            .flatMap { row -> siteNames.change(row.siteName).map { row.copy(siteName = it) } }
            .flatMap { row -> urls.change(row.url).map { row.copy(url = it) } }
            .flatMap { row -> row.imageUrl?.let { url -> imageUrls.change(url).map { row.copy(imageUrl = it) } } ?: Result.Success(row) }
}