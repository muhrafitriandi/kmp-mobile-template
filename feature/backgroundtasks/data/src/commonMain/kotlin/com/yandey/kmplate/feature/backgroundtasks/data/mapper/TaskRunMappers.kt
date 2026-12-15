package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import kotlin.time.Instant

/** A row written by an older release with a task or outcome this one doesn't know is left out. */
internal fun TaskRunLogEntity.toDomain(): TaskRun? {
    val task = DemoTask.entries.find { it.name == task }
    val outcome = RunOutcome.entries.find { it.toColumn() == outcome }
    if (task == null || outcome == null) return null
    return TaskRun(id = id, task = task, attempt = attempt, outcome = outcome, finishedAt = Instant.fromEpochMilliseconds(finishedAtMillis))
}

/** The stored text: lowercase, so a rename of the enum constant is a visible migration. */
internal fun RunOutcome.toColumn(): String = name.lowercase()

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