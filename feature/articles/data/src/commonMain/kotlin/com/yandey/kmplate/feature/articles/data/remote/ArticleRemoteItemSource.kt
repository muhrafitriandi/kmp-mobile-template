package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.cache.RemoteItemSource
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.feature.articles.data.local.StoredArticle
import com.yandey.kmplate.feature.articles.data.mapper.toStored

/** One article by id, not listed: the store keeps the place of one that is. */
internal class ArticleRemoteItemSource(private val remote: ArticleRemoteDataSource) : RemoteItemSource<Long, StoredArticle> {
    override suspend fun fetch(key: Long): Result<StoredArticle, DataError.Remote> = remote.fetchArticle(key).map { it.toStored(position = null) }
}