package com.yandey.kmplate.core.testing.network

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.header.HeaderProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

const val TEST_BASE_URL = "https://api.test.local/"
const val TEST_CLIENT_ID = "test-client"

val jsonHeaders: Headers = headersOf(HttpHeaders.ContentType, "application/json")

fun MockRequestHandleScope.respondJson(body: String, status: HttpStatusCode = HttpStatusCode.OK): HttpResponseData = respond(content = body, status = status, headers = jsonHeaders)

/** The device's network boundary: records every request and answers them in order with [responses]; the last one repeats. */
class TestServer(private vararg val responses: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
    val requests = mutableListOf<HttpRequestData>()

    fun engine(scope: TestScope): MockEngine = MockEngine(
        MockEngineConfig().apply {
            // Virtual time: retry back-off delays don't slow the tests down.
            dispatcher = StandardTestDispatcher(scope.testScheduler)
            addHandler { request ->
                requests += request
                responses[minOf(requests.lastIndex, responses.lastIndex)](request)
            }
        },
    )
}

class RecordingLogWriter : LogWriter() {
    val messages = mutableListOf<String>()

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?,
    ) {
        messages += message
    }
}

/** A signed-out user: no tokens, and a refresh never produces any. */
object NoTokens : TokenProvider {
    override suspend fun current(): BearerTokens? = null

    override suspend fun refresh(): BearerTokens? = null
}

/** A [NetworkConfig] for tests: [TEST_BASE_URL] and [TEST_CLIENT_ID] unless given. */
fun testNetworkConfig(
    baseUrl: String = TEST_BASE_URL,
    clientId: String = TEST_CLIENT_ID,
    logLevel: LogLevel = LogLevel.NONE,
): NetworkConfig = NetworkConfig(baseUrl = baseUrl, clientId = clientId, logLevel = logLevel)

/** The production client (`createHttpClient`) on top of [server]: the same plugins, envelope handling and retries as the app. */
fun testHttpClient(
    server: TestServer,
    scope: TestScope,
    headerProviders: List<HeaderProvider> = emptyList(),
    tokens: TokenProvider = NoTokens,
    logWriter: LogWriter = RecordingLogWriter(),
    logLevel: LogLevel = LogLevel.NONE,
    baseUrl: String = TEST_BASE_URL,
): HttpClient = createHttpClient(
    engine = server.engine(scope),
    config = testNetworkConfig(baseUrl = baseUrl, logLevel = logLevel),
    headerProviders = headerProviders,
    tokens = tokens,
    logger = Logger(loggerConfigInit(logWriter, minSeverity = Severity.Verbose)),
)