package com.yandey.kmplate.feature.publishers.data.remote

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.publishers.data.remote.model.response.NewsInfoResponse

internal interface PublisherRemoteDataSource {
    /** Every publisher, in one response. */
    suspend fun fetchPublishers(): Result<NewsInfoResponse, DataError.Remote>
}