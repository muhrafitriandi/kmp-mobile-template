package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.safeRawApiCall
import com.yandey.kmplate.feature.articles.data.remote.model.response.ArticlePageResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.koin.core.annotation.Factory

/** The public API has no response envelope, so it uses `safeRawApiCall` (kmp-network skill, "safeApiCall" section). */
@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {
    override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
        client.get(ArticlesEndpoints.ARTICLES) {
            parameter(ArticlesEndpoints.Query.LIMIT, limit)
            parameter(ArticlesEndpoints.Query.OFFSET, offset)
        }
    }
}