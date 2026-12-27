package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.download.FileDownloads
import com.yandey.kmplate.core.network.safeRawApiCall
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import com.yandey.kmplate.feature.articles.data.remote.resource.Articles
import io.ktor.client.HttpClient
import io.ktor.client.plugins.resources.get
import org.koin.core.annotation.Factory

/** The public API has no response envelope, so it uses `safeRawApiCall` (kmp-network skill, "safeApiCall" section). */
@Factory
internal class ArticleRemoteDataSourceImpl(
    private val client: HttpClient,
    private val downloads: FileDownloads,
) : ArticleRemoteDataSource {
    override suspend fun fetchPage(
        offset: Int,
        limit: Int,
        search: String?,
    ): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
        client.get(Articles(limit = limit, offset = offset, search = search))
    }

    override suspend fun fetchArticle(id: Long): Result<ArticleDto, DataError.Remote> = safeRawApiCall { client.get(Articles.ById(id)) }

    override suspend fun downloadPicture(url: String, onProgress: (Float) -> Unit): Result<LocalFile, DataError> =
        downloads.savePublicFile(url, name = url.substringBefore('?').substringAfterLast('/'), MAX_PICTURE_BYTES, onProgress)

    private companion object {
        const val MAX_PICTURE_BYTES = 25L * 1024 * 1024
    }
}