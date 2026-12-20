package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.plugins.logging.LogLevel
import kotlin.test.Test

class NetworkConfigTest {
    private val current = "sha256/" + "A".repeat(43) + "="
    private val backup = "sha256/" + "b+/9".repeat(10) + "xyz="

    @Test
    fun from_readsEveryValueOfThisModuleFromTheAppsEnvironment() {
        val environment = EnvironmentConfig(
            name = "qa",
            values = mapOf(
                "CORE_NETWORK_BASE_URL" to "https://qa.example.com/",
                "CORE_NETWORK_CLIENT_ID" to "app-qa",
                "CORE_NETWORK_HTTP_LOG_LEVEL" to "INFO",
                "CORE_NETWORK_CERT_PINS" to "$current,$backup",
            ),
        )

        NetworkConfig.from(CoreNetworkEnvironment(environment)) shouldBe NetworkConfig(
            baseUrl = "https://qa.example.com/",
            clientId = "app-qa",
            logLevel = LogLevel.INFO,
            certificatePins = listOf(current, backup),
        )
    }

    @Test
    fun none_turnsPinningOff() {
        parseCertificatePins(PINNING_OFF) shouldBe emptyList()
    }

    @Test
    fun twoOrMorePins_areKept_inOrder_withSpacesTrimmed() {
        parseCertificatePins("$current, $backup") shouldBe listOf(current, backup)
    }

    @Test
    fun aSinglePin_isRejected_becauseARotationWouldLockEveryAppOut() {
        shouldThrow<IllegalStateException> { parseCertificatePins(current) }.message shouldContain "at least 2"
    }

    @Test
    fun malformedPins_failAtStartup_insteadOfShippingWithoutPinning() {
        listOf("off", "None", "$current,", "sha1/${"A".repeat(27)}=,$current", "$current,sha256/tooShort=", "${current}x,$backup").forEach { value ->
            shouldThrow<IllegalStateException> { parseCertificatePins(value) }.message shouldContain "CERT_PINS"
        }
    }
}