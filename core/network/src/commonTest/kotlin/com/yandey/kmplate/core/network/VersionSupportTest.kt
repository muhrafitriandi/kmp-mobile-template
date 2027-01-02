package com.yandey.kmplate.core.network

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.testing.network.NoTokens
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class VersionSupportTest {
    private val support = VersionSupport()

    private fun TestScope.client(server: TestServer) = createHttpClient(server.engine(this), testNetworkConfig(), emptyList(), NoTokens, Logger, support)

    @Test
    fun aRefusedVersion_staysRefused_andTheRequestIsSentOnce() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.UpgradeRequired) }, { respondOk() })
        val client = client(server)

        safeApiCall<Unit> { client.get("a") }
        support.updateRequired.value shouldBe true
        server.requests.size shouldBe 1

        safeApiCall<Unit> { client.get("a") }
        support.updateRequired.value shouldBe true
    }

    @Test
    fun noOtherAnswer_asksForAnUpdate() = runTest {
        listOf(HttpStatusCode.BadRequest, HttpStatusCode.Forbidden, HttpStatusCode.Gone, HttpStatusCode.ServiceUnavailable).forEach { status ->
            safeApiCall<Unit> { client(TestServer({ respondError(status) })).get("a") }
        }
        safeApiCall<Unit> { client(TestServer({ respondOk() })).get("a") }

        support.updateRequired.value shouldBe false
    }
}