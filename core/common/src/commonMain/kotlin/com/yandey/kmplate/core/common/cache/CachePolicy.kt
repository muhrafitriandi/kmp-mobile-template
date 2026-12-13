package com.yandey.kmplate.core.common.cache

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The cache policy of every offline-first repository (kmp-data-layer, "Caching"): data refreshed at [refreshedAt] is fresh
 * for [ttl]. Never refreshed (null) is stale, and so is a [refreshedAt] in the future: the device clock went backwards, and
 * trusting it could keep old data forever.
 */
public fun isFresh(
    refreshedAt: Instant?,
    ttl: Duration,
    clock: Clock,
): Boolean = refreshedAt != null && clock.now() - refreshedAt in Duration.ZERO..<ttl