package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlin.test.Test

/** The hook of ADR 0006: interceptors bound by the app shell (Chucker) really sit in the OkHttp engine. */
class OkHttpEngineTest {
    private val config = NetworkConfig(baseUrl = "https://api.example.com/", clientId = "test", logLevel = LogLevel.NONE)

    @Test
    fun theAppShellsInterceptors_seeEveryRequest_withItsHeaders() = runTest {
        val seen = mutableListOf<String>()
        // Answers the call itself, so no request leaves the machine.
        val inspector = Interceptor { chain ->
            val request = chain.request()
            seen += "${request.url} ${request.header("X-Test")}"
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK").body("inspected".toResponseBody()).build()
        }
        val client = HttpClient(createOkHttpEngine(config, interceptors = listOf(inspector)))

        client.get("https://api.example.com/articles") { header("X-Test", "1") }.bodyAsText() shouldBe "inspected"

        seen shouldBe listOf("https://api.example.com/articles 1")
    }
}