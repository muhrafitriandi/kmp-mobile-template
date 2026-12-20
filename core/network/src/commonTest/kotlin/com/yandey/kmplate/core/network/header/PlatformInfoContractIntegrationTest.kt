package com.yandey.kmplate.core.network.header

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.network.di.CoreNetworkModule
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import io.kotest.matchers.string.shouldNotBeBlank
import kotlin.test.Test

/** The platform values behind `Accept-Language` and the device header, read from the real OS (device and simulator only). */
class PlatformInfoContractIntegrationTest {
    @Test
    fun theLanguageTag_isBcp47() {
        // "en", "en-US", "zh-Hans-CN": never the "en_US" form of a locale identifier, which no server reads as a language.
        currentLanguageTag() shouldMatch Regex("[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*")
    }

    @Test
    fun theDeviceInfo_isComplete() {
        val info = currentDeviceInfo(appVersion = "1.2.3")

        info.platform shouldBeIn listOf("android", "ios")
        info.osVersion.shouldNotBeBlank()
        info.model.shouldNotBeBlank()
        info.appVersion shouldBe "1.2.3"
    }

    @Test
    fun theDeviceInfoBinding_takesTheVersionFromAppInfo() {
        CoreNetworkModule().deviceInfo(AppInfo(version = "9.8.7 (42)", environment = "qa")).appVersion shouldBe "9.8.7 (42)"
    }
}