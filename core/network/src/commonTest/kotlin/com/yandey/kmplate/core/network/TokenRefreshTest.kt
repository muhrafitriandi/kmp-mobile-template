package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * The `TokenProvider` contract says refresh is single-flight. Ktor's `Auth` plugin already guarantees it (its token holder
 * shares one refresh between concurrent 401s); this test proves it on the production client, on JVM and iOS.
 */
class TokenRefreshTest {
    private class CountingTokens(private val refreshed: BearerTokens?) : TokenProvider {
        var refreshes = 0

        override suspend fun current() = BearerTokens(accessToken = EXPIRED, refreshToken = "refresh")

        override suspend fun refresh(): BearerTokens? {
            refreshes++
            delay(REFRESH_TIME_MS) // long enough for every request to get its 401 first
            return refreshed
        }
    }

    // 401 for anything but the fresh token, like a backend whose access token expired.
    private val server = TestServer({ request ->
        if (request.headers[HttpHeaders.Authorization] == "Bearer $FRESH") {
            respondJson("""{"success":true}""")
        } else {
            respondError(HttpStatusCode.Unauthorized)
        }
    })

    @Test
    fun concurrent401s_refreshOnce_andEveryRequestRetriesWithTheNewToken() = runTest {
        val tokens = CountingTokens(refreshed = BearerTokens(accessToken = FRESH, refreshToken = "refresh"))
        val client = testHttpClient(server, this, tokens = tokens)

        val results = List(REQUESTS) { index -> async { safeApiCall<Unit> { client.get("item/$index") } } }.awaitAll()

        tokens.refreshes shouldBe 1
        results.forEach { it.shouldBeInstanceOf<Result.Success<Unit>>() }
        server.requests.filter { it.headers[HttpHeaders.Authorization] == "Bearer $FRESH" }.size shouldBe REQUESTS
    }

    @Test
    fun aRefusedRefresh_endsEveryRequestWithUnauthorized_afterOneRefresh() = runTest {
        val tokens = CountingTokens(refreshed = null)
        val client = testHttpClient(server, this, tokens = tokens)

        val results = List(REQUESTS) { index -> async { safeApiCall<Unit> { client.get("item/$index") } } }.awaitAll()

        tokens.refreshes shouldBe 1
        results.forEach { it.shouldBeInstanceOf<Result.Failure<*>>() }
    }

    private companion object {
        const val EXPIRED = "expired-token"
        const val FRESH = "fresh-token"
        const val REQUESTS = 5
        const val REFRESH_TIME_MS = 100L
    }
}