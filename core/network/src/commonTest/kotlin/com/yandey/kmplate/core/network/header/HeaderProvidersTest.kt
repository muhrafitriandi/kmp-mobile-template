package com.yandey.kmplate.core.network.header

import com.yandey.kmplate.core.common.locale.AppLanguages
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

class HeaderProvidersTest {
    @Test
    fun acceptLanguage_sendsTheLanguageTheUiShows() = runTest {
        AcceptLanguageHeaderProvider().provide() shouldBe (HttpHeaders.AcceptLanguage to AppLanguages.uiLocaleTag(currentLanguageTag()))
    }

    @Test
    fun requestId_isANewUuidForEveryRequest() = runTest {
        val provider = RequestIdHeaderProvider()

        val first = provider.provide()
        val second = provider.provide()

        first.first shouldBe HttpHeaderNames.REQUEST_ID
        first.second shouldMatch UUID
        second.second shouldMatch UUID
        first.second shouldNotBe second.second
    }

    @Test
    fun deviceInfo_isJsonWithTheBackendFieldNames_unicodeIntact() = runTest {
        val info = DeviceInfo(platform = "Android", osVersion = "16", model = "Pixel \"Fold\" 👨‍👩‍👧‍👦 ü", appVersion = "1.0.0")

        val (name, value) = DeviceInfoHeaderProvider(info).provide()

        name shouldBe HttpHeaderNames.DEVICE_INFO
        val json = Json.parseToJsonElement(value).jsonObject
        json.keys shouldBe setOf("platform", "osVersion", "model", "appVersion")
        json.getValue("model").jsonPrimitive.content shouldBe info.model
    }

    @Test
    fun deviceInfo_isTheSameOnEveryRequest() = runTest {
        val provider = DeviceInfoHeaderProvider(DeviceInfo("iOS", "26.1", "iPhone", "1.0.0"))

        provider.provide() shouldBe provider.provide()
    }

    @Test
    fun clientId_sendsTheConfiguredId() = runTest {
        ClientIdHeaderProvider(testNetworkConfig(clientId = "client-42")).provide() shouldBe (HttpHeaderNames.CLIENT_ID to "client-42")
    }

    private companion object {
        val UUID = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    }
}