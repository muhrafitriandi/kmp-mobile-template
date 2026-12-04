package com.yandey.kmplate.core.testing.time

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TestClockTest {
    @Test
    fun now_standsStill_untilTheTestMovesIt() {
        val clock = TestClock()

        clock.now() shouldBe TestClock.DEFAULT_INSTANT
        clock.now() shouldBe TestClock.DEFAULT_INSTANT
    }

    @Test
    fun advanceBy_addsUpEveryStep() {
        val clock = TestClock()

        clock.advanceBy(1.minutes)
        clock.advanceBy(30.seconds)

        clock.now() shouldBe TestClock.DEFAULT_INSTANT + 90.seconds
    }

    @Test
    fun now_canGoBackwards_likeAnNtpCorrection() {
        val clock = TestClock()

        clock.advanceBy((-5).seconds)

        clock.now() shouldBe TestClock.DEFAULT_INSTANT - 5.seconds
    }
}