package com.yandey.kmplate.core.security.integrity

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class IntegrityConfigTest {
    @Test
    fun aCertificate_isReadAsKeytoolPrintsIt_orAsPlainHex() {
        val hex = "0a1b".repeat(16)

        IntegrityConfig.of(enabled = true, signingCert = hex.uppercase().chunked(2).joinToString(":")).signingCertificate shouldBe hex
        IntegrityConfig.of(enabled = true, signingCert = hex).signingCertificate shouldBe hex
        IntegrityConfig.of(enabled = true, signingCert = "none").signingCertificate shouldBe null
    }

    @Test
    fun aWrongCertificate_failsAtStartup_insteadOfNeverMatching() {
        listOf("", "None", "sha256/abc", "0a1b".repeat(10), "zz".repeat(32)).forEach { value ->
            withClue(value) { shouldThrow<IllegalStateException> { IntegrityConfig.of(enabled = true, signingCert = value) } }
        }
    }
}