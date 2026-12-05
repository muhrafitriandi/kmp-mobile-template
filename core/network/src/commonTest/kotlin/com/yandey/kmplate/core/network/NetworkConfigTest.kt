package com.yandey.kmplate.core.network

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class NetworkConfigTest {
    private val current = "sha256/" + "A".repeat(43) + "="
    private val backup = "sha256/" + "b+/9".repeat(10) + "xyz="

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