package com.yandey.kmplate.feature.backgroundtasks.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

/** One thing that happened to a [DemoTask]: what the user asked for, what the platform said, what the task did. */
data class TaskEvent(
    val id: Long,
    val task: DemoTask,
    val at: Instant,
    val kind: TaskEventKind,
)

/** What happened. Before a run there is no attempt; from [Started] on, each event names the attempt it belongs to. */
sealed interface TaskEventKind {
    /** The platform accepted it. It starts after [startsIn] at the earliest, and only once online when [needsNetwork]. */
    data class Scheduled(
        val startsIn: Duration,
        val needsNetwork: Boolean = false,
    ) : TaskEventKind

    /** Unique work tapped with "keep" while one was waiting or running: nothing new was scheduled. */
    data object KeptExisting : TaskEventKind

    /** Unique work tapped with "replace" while one was waiting or running: that one is cancelled, this one starts over. */
    data class Replaced(val startsIn: Duration) : TaskEventKind

    /** The platform didn't accept it (iOS: Background App Refresh off, the simulator, too many waiting). */
    data class Refused(val reason: BackgroundTasksError.Refusal) : TaskEventKind

    /** The user tapped cancel. A waiting run never starts; a running one stops at its next suspension point ([Cancelled]). */
    data object CancelRequested : TaskEventKind

    data class Started(val attempt: Int) : TaskEventKind

    data class Succeeded(val attempt: Int) : TaskEventKind

    /** It asked to run again; the platform starts attempt `attempt + 1` after [nextIn] at the earliest. */
    data class Retrying(
        val attempt: Int,
        val nextIn: Duration,
    ) : TaskEventKind

    /** It failed for good: it said so, or it asked for a retry on its last attempt ([gaveUp]). */
    data class Failed(
        val attempt: Int,
        val gaveUp: Boolean = false,
    ) : TaskEventKind

    /** It was stopped while it ran: by the user, or by the platform (a lost constraint, an expired iOS window). */
    data class Cancelled(val attempt: Int) : TaskEventKind

    /** The cleanup removed [count] events older than a week. */
    data class Pruned(
        val attempt: Int,
        val count: Int,
    ) : TaskEventKind
}