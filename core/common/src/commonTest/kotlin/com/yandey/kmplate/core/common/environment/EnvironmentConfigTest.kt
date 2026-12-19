package com.yandey.kmplate.core.common.environment

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class EnvironmentConfigTest {
    private val config = EnvironmentConfig(
        name = "qa",
        values = mapOf(
            "CORE_NETWORK_BASE_URL" to "https://qa.example.com/",
            "CORE_NETWORK_PINNING" to "false",
            "CORE_NETWORK_RETRIES" to "3",
            "CORE_NETWORK_TIMEOUT_MS" to "9000000000",
        ),
    )

    @Test
    fun readsEachTypeByItsKey() {
        config.string("CORE_NETWORK_BASE_URL") shouldBe "https://qa.example.com/"
        config.boolean("CORE_NETWORK_PINNING") shouldBe false
        config.int("CORE_NETWORK_RETRIES") shouldBe 3
        config.long("CORE_NETWORK_TIMEOUT_MS") shouldBe 9_000_000_000L
    }

    @Test
    fun missingKey_failsWithTheEnvironmentAndKeyNamed() {
        val error = shouldThrow<IllegalStateException> { config.string("CORE_NETWORK_CLIENT_ID") }
        error.message shouldContain "qa"
        error.message shouldContain "CORE_NETWORK_CLIENT_ID"
    }

    @Test
    fun booleanAcceptsOnlyTrueOrFalse() {
        shouldThrow<IllegalArgumentException> { EnvironmentConfig("dev", mapOf("K" to "TRUE")).boolean("K") }
    }
}