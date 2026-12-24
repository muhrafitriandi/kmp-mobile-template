package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.paging.Page
import com.yandey.kmplate.core.common.paging.RemotePageSource
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.feature.articles.data.mapper.nextOffset
import com.yandey.kmplate.feature.articles.data.mapper.toEntities

/** Offset paging: the key is the position of the page's first article. */
internal class ArticleRemotePageSource(
    private val remote: ArticleRemoteDataSource,
    private val pageSize: Int,
) : RemotePageSource<Int, ArticleEntity> {
    override suspend fun fetch(key: Int): Result<Page<Int, ArticleEntity>, DataError.Remote> =
        remote.fetchPage(offset = key, limit = pageSize).map { page -> Page(items = page.toEntities(key), nextKey = page.nextOffset(key)) }
}