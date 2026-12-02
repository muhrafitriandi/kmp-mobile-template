package com.yandey.kmplate.core.testing.time

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A [Clock] that only moves when the test moves it: fixed by default, [advanceBy] or set [now] (also backwards) to move it. */
class TestClock(var now: Instant = DEFAULT_INSTANT) : Clock {
    override fun now(): Instant = now

    fun advanceBy(duration: Duration) {
        now += duration
    }

    companion object {
        /** 2026-01-01T00:00:00Z: a fixed, readable starting point. */
        val DEFAULT_INSTANT: Instant = Instant.fromEpochSeconds(1_767_225_600)
    }
}