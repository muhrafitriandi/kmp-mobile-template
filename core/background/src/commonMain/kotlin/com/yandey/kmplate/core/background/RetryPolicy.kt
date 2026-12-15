package com.yandey.kmplate.core.background

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/**
 * When a task that returned [TaskOutcome.Retry] runs again, and when it stops trying.
 *
 * @property maxAttempts Attempts in all, the first included. A [TaskOutcome.Retry] on the last one becomes a [TaskOutcome.Failure].
 * @property backoff How the delay grows between attempts.
 * @property initialDelay The delay before the second attempt: at least 10 s, WorkManager's minimum.
 */
data class RetryPolicy(
    val maxAttempts: Int = 3,
    val backoff: Backoff = Backoff.Exponential,
    val initialDelay: Duration = 30.seconds,
) {
    init {
        require(maxAttempts in 1..MAX_ATTEMPTS) { "maxAttempts must be in 1..$MAX_ATTEMPTS, was $maxAttempts" }
        require(initialDelay >= MIN_DELAY) { "initialDelay must be at least $MIN_DELAY, was $initialDelay" }
    }

    /** The delay before [attempt] (2 or more): linear grows by [initialDelay] each time, exponential doubles; at most 5 h, as on Android. */
    fun delayBefore(attempt: Int): Duration {
        require(attempt >= 2) { "attempt $attempt has no delay before it: the first attempt runs when scheduled" }
        val steps = attempt - 2
        val delay = when (backoff) {
            Backoff.Linear -> initialDelay * (steps + 1)
            Backoff.Exponential -> if (steps >= MAX_DOUBLINGS) MAX_DELAY else initialDelay * (1 shl steps)
        }
        return minOf(delay, MAX_DELAY)
    }

    /** Common policies. */
    companion object {
        /** Three attempts, 30 s then 60 s apart. */
        val Default: RetryPolicy = RetryPolicy()

        /** One attempt: a [TaskOutcome.Retry] is a [TaskOutcome.Failure]. */
        val NoRetry: RetryPolicy = RetryPolicy(maxAttempts = 1)

        private const val MAX_ATTEMPTS = 20
        private const val MAX_DOUBLINGS = 20
        private val MIN_DELAY = 10.seconds
        private val MAX_DELAY = 5.hours
    }
}

/** How the delay between attempts grows. */
enum class Backoff {
    /** initialDelay, 2 × initialDelay, 3 × initialDelay, … */
    Linear,

    /** initialDelay, 2 × initialDelay, 4 × initialDelay, … */
    Exponential,
}