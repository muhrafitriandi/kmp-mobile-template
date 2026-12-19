package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import kotlin.time.Instant

/** A stored name: lowercase, so renaming an enum constant is a visible migration. */
internal fun TimerEnd.toColumn(): String = name.lowercase()

/** An end this release doesn't know reads as "stopped mid-count" (null): the count itself is still right. */
internal fun TimerRunEntity.toDomain(): TimerRun = TimerRun(
    attempt = attempt,
    totalSeconds = totalSeconds,
    elapsedSeconds = elapsedSeconds,
    startedAt = Instant.fromEpochMilliseconds(startedAtMillis),
    lastBeatAt = Instant.fromEpochMilliseconds(lastBeatAtMillis),
    end = TimerEnd.entries.find { it.toColumn() == ended },
)

internal fun TaskStatus.toDemoStatus(): DemoTaskStatus = when (this) {
    TaskStatus.NotScheduled -> DemoTaskStatus.Idle
    TaskStatus.Pending -> DemoTaskStatus.Pending
    TaskStatus.Running -> DemoTaskStatus.Running
    TaskStatus.Succeeded -> DemoTaskStatus.Succeeded
    TaskStatus.Failed -> DemoTaskStatus.Failed
    TaskStatus.Cancelled -> DemoTaskStatus.Cancelled
}

internal fun ScheduleError.toBackgroundTasksError(): BackgroundTasksError = BackgroundTasksError.NotScheduled(
    when (this) {
        ScheduleError.NotPermitted -> BackgroundTasksError.Refusal.NotPermitted
        ScheduleError.Unavailable -> BackgroundTasksError.Refusal.Unavailable
        ScheduleError.TooManyPending -> BackgroundTasksError.Refusal.TooManyPending
        ScheduleError.PayloadTooLarge, is ScheduleError.Platform -> BackgroundTasksError.Refusal.Other
    },
)