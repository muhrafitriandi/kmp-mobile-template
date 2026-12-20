package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.header.ClientIdHeaderProvider
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.network.header.HttpHeaderNames
import com.yandey.kmplate.core.testing.network.RecordingLogWriter
import com.yandey.kmplate.core.testing.network.TEST_CLIENT_ID
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class HttpClientFactoryTest {
    private val ok = TestServer({ respondJson("""{"success":true}""") })

    @Test
    fun idempotentRequest_isRetriedOnServerErrors_upToTheLimit() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.ServiceUnavailable) })

        val result = safeApiCall<Unit> { testHttpClient(server, this).get("a") }

        result shouldBe Result.Failure(DataError.Network.SERVICE_UNAVAILABLE)
        server.requests.size shouldBe 1 + HttpClientDefaults.MAX_RETRIES
    }

    @Test
    fun idempotentRequest_succeedsWhenARetrySucceeds() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadGateway) }, { respondJson("""{"success":true}""") })

        safeApiCall<Unit> { testHttpClient(server, this).get("a") } shouldBe Result.Success(Unit)
        server.requests.size shouldBe 2
    }

    @Test
    fun post_isNeverRetried() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.InternalServerError) })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") }

        server.requests.size shouldBe 1
    }

    @Test
    fun clientErrors_areNeverRetried() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadRequest) })

        safeApiCall<Unit> { testHttpClient(server, this).get("a") }

        server.requests.size shouldBe 1
    }

    @Test
    fun commonHeaders_areAdded_butBlankOrNullOnesAreSkipped() = runTest {
        val providers = listOf(
            ClientIdHeaderProvider(testNetworkConfig()),
            HeaderProvider { "X-Blank" to "  " },
            HeaderProvider { null },
        )

        safeApiCall<Unit> { testHttpClient(ok, this, headerProviders = providers).get("a") }

        val headers = ok.requests.single().headers
        headers[HttpHeaderNames.CLIENT_ID] shouldBe TEST_CLIENT_ID
        headers["X-Blank"] shouldBe null
    }

    @Test
    fun aHeaderSetByTheRequest_isNeverOverriddenByAProvider() = runTest {
        val providers = listOf(ClientIdHeaderProvider(testNetworkConfig()))

        safeApiCall<Unit> { testHttpClient(ok, this, headerProviders = providers).get("a") { header(HttpHeaderNames.CLIENT_ID, "explicit") } }

        ok.requests.single().headers.getAll(HttpHeaderNames.CLIENT_ID) shouldBe listOf("explicit")
    }

    @Test
    fun bearerToken_isSent_andSecretHeadersAreSanitizedInLogs() = runTest {
        val tokens = object : TokenProvider {
            override suspend fun current() = BearerTokens(accessToken = "secret-token", refreshToken = null)

            override suspend fun refresh(): BearerTokens? = null
        }
        val logs = RecordingLogWriter()
        val client = testHttpClient(
            ok,
            this,
            headerProviders = listOf(ClientIdHeaderProvider(testNetworkConfig())),
            tokens = tokens,
            logWriter = logs,
            logLevel = LogLevel.HEADERS,
        )

        safeApiCall<Unit> { client.get("a") }

        ok.requests.single().headers[HttpHeaders.Authorization] shouldBe "Bearer secret-token"
        val logText = logs.messages.joinToString("\n")
        withClue("nothing was logged") { logText.isNotEmpty() shouldBe true }
        withClue(logText) { ("secret-token" in logText) shouldBe false }
        withClue(logText) { (TEST_CLIENT_ID in logText) shouldBe false }
    }

    @Test
    fun parseLogLevel_acceptsKtorNames_andRejectsAnythingElseClearly() {
        parseLogLevel("BODY") shouldBe LogLevel.BODY
        val error = runCatching { parseLogLevel("body") }.exceptionOrNull()
        withClue("$error") { (error is IllegalStateException && "HTTP_LOG_LEVEL" in error.message.orEmpty()) shouldBe true }
    }
}