package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse

internal interface ArticleRemoteDataSource {
    /** The page at [offset]; with [search], of the articles that match it. */
    suspend fun fetchPage(
        offset: Int,
        limit: Int,
        search: String? = null,
    ): Result<ArticlePageResponse, DataError.Remote>

    /** One article; `DataError.Network.NOT_FOUND` when the server has none with [id]. */
    suspend fun fetchArticle(id: Long): Result<ArticleDto, DataError.Remote>

    /** The picture at [url], on any host, as a file. */
    suspend fun downloadPicture(url: String, onProgress: (Float) -> Unit): Result<LocalFile, DataError>
}