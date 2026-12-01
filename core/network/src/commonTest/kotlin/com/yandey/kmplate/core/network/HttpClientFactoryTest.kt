package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.header.ClientIdHeaderProvider
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.network.header.HttpHeaderNames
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HttpClientFactoryTest {
    private val ok = TestServer({ respondJson("""{"success":true}""") })

    @Test
    fun idempotentRequest_isRetriedOnServerErrors_upToTheLimit() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.ServiceUnavailable) })

        val result = safeApiCall<Unit> { testHttpClient(server, this).get("a") }

        assertEquals(Result.Failure(DataError.Network.SERVICE_UNAVAILABLE), result)
        assertEquals(1 + HttpClientDefaults.MAX_RETRIES, server.requests.size)
    }

    @Test
    fun idempotentRequest_succeedsWhenARetrySucceeds() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadGateway) }, { respondJson("""{"success":true}""") })

        assertEquals(Result.Success(Unit), safeApiCall<Unit> { testHttpClient(server, this).get("a") })
        assertEquals(2, server.requests.size)
    }

    @Test
    fun post_isNeverRetried() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.InternalServerError) })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") }

        assertEquals(1, server.requests.size)
    }

    @Test
    fun clientErrors_areNeverRetried() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadRequest) })

        safeApiCall<Unit> { testHttpClient(server, this).get("a") }

        assertEquals(1, server.requests.size)
    }

    @Test
    fun commonHeaders_areAdded_butBlankOrNullOnesAreSkipped() = runTest {
        val providers = listOf(
            ClientIdHeaderProvider(TEST_CLIENT_ID),
            HeaderProvider { "X-Blank" to "  " },
            HeaderProvider { null },
        )

        safeApiCall<Unit> { testHttpClient(ok, this, headerProviders = providers).get("a") }

        val headers = ok.requests.single().headers
        assertEquals(TEST_CLIENT_ID, headers[HttpHeaderNames.CLIENT_ID])
        assertNull(headers["X-Blank"])
    }

    @Test
    fun aHeaderSetByTheRequest_isNeverOverriddenByAProvider() = runTest {
        val providers = listOf(ClientIdHeaderProvider(TEST_CLIENT_ID))

        safeApiCall<Unit> { testHttpClient(ok, this, headerProviders = providers).get("a") { header(HttpHeaderNames.CLIENT_ID, "explicit") } }

        assertEquals(listOf("explicit"), ok.requests.single().headers.getAll(HttpHeaderNames.CLIENT_ID))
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
            headerProviders = listOf(ClientIdHeaderProvider(TEST_CLIENT_ID)),
            tokens = tokens,
            logWriter = logs,
            logLevel = LogLevel.HEADERS,
        )

        safeApiCall<Unit> { client.get("a") }

        assertEquals("Bearer secret-token", ok.requests.single().headers[HttpHeaders.Authorization])
        val logText = logs.messages.joinToString("\n")
        assertTrue(logText.isNotEmpty(), "nothing was logged")
        assertFalse("secret-token" in logText, logText)
        assertFalse(TEST_CLIENT_ID in logText, logText)
    }

    @Test
    fun parseLogLevel_acceptsKtorNames_andRejectsAnythingElseClearly() {
        assertEquals(LogLevel.BODY, parseLogLevel("BODY"))
        val error = runCatching { parseLogLevel("body") }.exceptionOrNull()
        assertTrue(error is IllegalStateException && "HTTP_LOG_LEVEL" in error.message.orEmpty(), "$error")
    }
}