package com.yandey.kmplate.core.testing.time

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TestClockTest {
    @Test
    fun `stands still until the test moves it`() {
        val clock = TestClock()

        clock.now() shouldBe TestClock.DEFAULT_INSTANT
        clock.now() shouldBe TestClock.DEFAULT_INSTANT
    }

    @Test
    fun `advanceBy adds up every step`() {
        val clock = TestClock()

        clock.advanceBy(1.minutes)
        clock.advanceBy(30.seconds)

        clock.now() shouldBe TestClock.DEFAULT_INSTANT + 90.seconds
    }

    @Test
    fun `can go backwards like an NTP correction`() {
        val clock = TestClock()

        clock.advanceBy((-5).seconds)

        clock.now() shouldBe TestClock.DEFAULT_INSTANT - 5.seconds
    }
}