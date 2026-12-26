package com.yandey.kmplate.core.network

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.network.header.HttpHeaderNames
import com.yandey.kmplate.core.testing.network.RecordingLogWriter
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

private const val URL = "https://images.example.com/moon.png"

class MediaHttpClientTest {
    private val log = RecordingLogWriter()

    private fun TestScope.media(server: TestServer, logLevel: LogLevel = LogLevel.NONE) =
        createMediaHttpClient(server.engine(this), testNetworkConfig(logLevel = logLevel), Logger(loggerConfigInit(log, minSeverity = Severity.Verbose))).client

    @Test
    fun aStrangersHost_learnsNothingAboutTheUserOrTheApp() = runTest {
        val server = TestServer({ respond("bytes") })

        media(server).get(URL)

        val headers = server.requests.single().headers
        headers[HttpHeaders.Authorization] shouldBe null
        headers.names().filter { it.startsWith("X-") }.shouldBeEmpty()
        headers[HttpHeaderNames.CLIENT_ID] shouldBe null
    }

    @Test
    fun aRedirect_isFollowed_becauseImagesMoveToOtherHosts() = runTest {
        val server = TestServer(
            { respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "https://cdn.example.com/moon.png")) },
            { respond("bytes") },
        )

        media(server).get(URL).bodyAsText() shouldBe "bytes"

        server.requests.last().url.host shouldBe "cdn.example.com"
    }

    @Test
    fun aServerError_isRetried_andAMissingFile_isAnAnswerNotAnException() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadGateway) }, { respondError(HttpStatusCode.NotFound) })

        media(server).get(URL).status shouldBe HttpStatusCode.NotFound

        server.requests.size shouldBe 2
    }

    @Test
    fun aHostThatKeepsFailing_isTriedTwiceOnly() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.BadGateway) })

        media(server).get(URL).status shouldBe HttpStatusCode.BadGateway

        server.requests.size shouldBe 2
    }

    @Test
    fun theLog_neverHoldsAFilesContent_evenWhenTheApisLogDoes() = runTest {
        media(TestServer({ respond("secret-picture") }), LogLevel.ALL).get(URL).bodyAsText()

        log.messages.shouldNotBeEmpty()
        log.messages.filter { "secret-picture" in it }.shouldBeEmpty()
    }
}