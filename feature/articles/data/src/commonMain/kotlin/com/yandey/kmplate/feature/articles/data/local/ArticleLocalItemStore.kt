package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.cache.LocalItemStore
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.database.articles.ArticleEntity
import kotlin.time.Instant

internal class ArticleLocalItemStore(private val local: ArticleLocalDataSource) : LocalItemStore<Long, ArticleEntity> {
    override suspend fun storedAt(key: Long): Result<Instant?, DataError.Local> = local.storedAtMillis(key).map { millis -> millis?.let(Instant::fromEpochMilliseconds) }

    override suspend fun save(item: ArticleEntity, storedAt: Instant): EmptyResult<DataError.Local> = local.saveArticle(item.copy(storedAtMillis = storedAt.toEpochMilliseconds()))
}