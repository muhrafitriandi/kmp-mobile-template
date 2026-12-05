package com.yandey.kmplate.core.common.cache

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class CachePolicyTest {
    private val now = Instant.parse("2026-12-05T10:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val ttl = 15.minutes

    @Test
    fun neverRefreshed_isStale() {
        isFresh(refreshedAt = null, ttl = ttl, clock = clock) shouldBe false
    }

    @Test
    fun withinTheTtl_isFresh_includingRightNow() {
        isFresh(refreshedAt = now, ttl = ttl, clock = clock) shouldBe true
        isFresh(refreshedAt = now - ttl + 1.milliseconds, ttl = ttl, clock = clock) shouldBe true
    }

    @Test
    fun atOrPastTheTtl_isStale() {
        isFresh(refreshedAt = now - ttl, ttl = ttl, clock = clock) shouldBe false
        isFresh(refreshedAt = now - ttl * 2, ttl = ttl, clock = clock) shouldBe false
    }

    @Test
    fun aRefreshInTheFuture_isStale_theClockWentBackwards() {
        isFresh(refreshedAt = now + 1.milliseconds, ttl = ttl, clock = clock) shouldBe false
    }
}