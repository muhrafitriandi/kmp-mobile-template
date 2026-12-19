package com.yandey.kmplate.feature.backgroundtasks.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * One attempt of [DemoTask.Timer], as far as it got. [elapsedSeconds] are the seconds it really counted; the clock time
 * between [startedAt] and [lastBeatAt] can be longer when the system paused the app while it ran.
 */
data class TimerRun(
    val attempt: Int,
    val totalSeconds: Int,
    val elapsedSeconds: Int,
    val startedAt: Instant,
    val lastBeatAt: Instant,
    /** Null while it counts, or when the app's process stopped before the count ended. */
    val end: TimerEnd?,
) {
    /** The clock time the count did not advance: the system paused the app (or a debugger did). Never negative. */
    val pausedFor: Duration
        get() = ((lastBeatAt - startedAt) - elapsedSeconds.seconds).coerceAtLeast(Duration.ZERO)
}

/** How a [TimerRun] ended. */
enum class TimerEnd {
    /** It counted to the end. */
    Finished,

    /** It was stopped while it counted: by the user, or by the platform (a lost constraint, an expired iOS window). */
    Cancelled,
}