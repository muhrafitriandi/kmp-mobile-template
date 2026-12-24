package com.yandey.kmplate.feature.publishers.data.remote

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.TEST_BASE_URL
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import com.yandey.kmplate.feature.publishers.data.remote.model.response.NewsInfoResponse
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** The data source on the production `HttpClient` with a MockEngine server (kmp-integration-testing, host-safe). */
class PublisherRemoteDataSourceImplTest {
    private fun TestScope.source(server: TestServer) = PublisherRemoteDataSourceImpl(testHttpClient(server, this))

    @Test
    fun thePublishers_areRequestedOnce_andParsed() = runTest {
        val server = TestServer({ respondJson("""{"version":"4.0.0","news_sites":["NASA","ESA"]}""") })

        source(server).fetchPublishers() shouldBe Result.Success(NewsInfoResponse(listOf("NASA", "ESA")))
        server.requests.single().url.toString() shouldBe "${TEST_BASE_URL}v4/info/"
    }

    @Test
    fun aBodyWithoutPublishers_isAnError_soItNeverEmptiesTheCache() = runTest {
        val server = TestServer({ respondJson("""{"version":"4.0.0"}""") })

        source(server).fetchPublishers() shouldBe Result.Failure(DataError.Network.SERIALIZATION)
    }
}