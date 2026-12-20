package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.safeRawApiCall
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticleDto
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import com.yandey.kmplate.feature.articles.data.remote.resource.Articles
import io.ktor.client.HttpClient
import io.ktor.client.plugins.resources.get
import org.koin.core.annotation.Factory

/** The public API has no response envelope, so it uses `safeRawApiCall` (kmp-network skill, "safeApiCall" section). */
@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {
    override suspend fun fetchPage(
        offset: Int,
        limit: Int,
        search: String?,
    ): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
        client.get(Articles(limit = limit, offset = offset, search = search))
    }

    override suspend fun fetchArticle(id: Long): Result<ArticleDto, DataError.Remote> = safeRawApiCall { client.get(Articles.ById(id)) }
}