package com.yandey.kmplate.core.presentation.image

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class FailedImagesTest {
    private val time = TestTimeSource()
    private val failed = FailedImages(time)

    private fun fail(url: String, took: Duration = 1.seconds) = failed.add(url, took)

    @Test
    fun aFailedPicture_isKnown_untilItLoads() {
        fail("a")
        ("a" in failed) shouldBe true

        failed.remove("a")
        ("a" in failed) shouldBe false
    }

    @Test
    fun aQuickFailure_isFreeToTryAgain() {
        fail("a", took = FailedImages.SLOW_FAILURE - 1.milliseconds)

        failed.pauseLeft("a") shouldBe Duration.ZERO
        failed.pauseLeft("never failed") shouldBe Duration.ZERO
    }

    @Test
    fun aSlowFailure_waits_andStaysKnownAfterThat() {
        fail("a", took = FailedImages.SLOW_FAILURE)
        failed.pauseLeft("a") shouldBe FailedImages.RETRY_PAUSE

        time += 45.seconds
        failed.pauseLeft("a") shouldBe 15.seconds

        time += 45.seconds
        failed.pauseLeft("a") shouldBe Duration.ZERO
        ("a" in failed) shouldBe true
    }

    @Test
    fun aFullList_forgetsTheOldestOnly() {
        repeat(FailedImages.LIMIT + 1) { fail("$it") }

        ("0" in failed) shouldBe false
        ("1" in failed) shouldBe true
        ("${FailedImages.LIMIT}" in failed) shouldBe true
    }

    @Test
    fun aPictureThatFailsAgain_takesNoSecondPlace() {
        repeat(FailedImages.LIMIT) { fail("$it") }
        fail("5")

        ("0" in failed) shouldBe true
    }
}