package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.cache.RemoteItemSource
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.feature.articles.data.mapper.toEntity

/** One article by id, not listed: the store keeps the place of one that is. */
internal class ArticleRemoteItemSource(private val remote: ArticleRemoteDataSource) : RemoteItemSource<Long, ArticleEntity> {
    override suspend fun fetch(key: Long): Result<ArticleEntity, DataError.Remote> = remote.fetchArticle(key).map { it.toEntity(position = null) }
}