package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.safeRawApiCall
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The real engine of each platform (OkHttp on Android, Darwin on iOS) and `platformNetworkError` must report the same
 * failure as the same [DataError.Network]. Runs on an Android device and the iOS simulator; no request leaves the device
 * (an `.invalid` host never resolves, and nothing listens on port 9 of the loopback address).
 */
class PlatformEngineContractIntegrationTest {
    private val client = HttpClient(createPlatformEngine(CONFIG)) { expectSuccess = true }

    @AfterTest
    fun closeClient() = client.close()

    @Test
    fun aHostThatDoesNotResolve_isNoInternet() = runTest {
        safeRawApiCall<String> { client.get("https://kmplate-contract.invalid/") } shouldBe Result.Failure(DataError.Network.NO_INTERNET)
    }

    @Test
    fun aRefusedConnection_isNoInternet() = runTest {
        safeRawApiCall<String> { client.get("https://127.0.0.1:9/") } shouldBe Result.Failure(DataError.Network.NO_INTERNET)
    }

    private companion object {
        val CONFIG = NetworkConfig(baseUrl = "https://kmplate-contract.invalid/", clientId = "contract-test", logLevel = LogLevel.NONE)
    }
}