package com.yandey.kmplate.feature.publishers.data.remote

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.safeRawApiCall
import com.yandey.kmplate.feature.publishers.data.remote.model.response.NewsInfoResponse
import com.yandey.kmplate.feature.publishers.data.remote.resource.NewsInfo
import io.ktor.client.HttpClient
import io.ktor.client.plugins.resources.get
import org.koin.core.annotation.Factory

/** The public API has no response envelope, so it uses `safeRawApiCall` (kmp-network skill, "safeApiCall" section). */
@Factory
internal class PublisherRemoteDataSourceImpl(private val client: HttpClient) : PublisherRemoteDataSource {
    override suspend fun fetchPublishers(): Result<NewsInfoResponse, DataError.Remote> = safeRawApiCall { client.get(NewsInfo()) }
}