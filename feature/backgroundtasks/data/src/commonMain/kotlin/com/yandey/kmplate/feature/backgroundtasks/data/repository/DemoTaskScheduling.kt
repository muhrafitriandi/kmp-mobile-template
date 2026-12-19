package com.yandey.kmplate.feature.backgroundtasks.data.repository

import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoPayload
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// How each sample task is scheduled, and what scheduling it is recorded as: pure rules, kept out of the repository.

/** Long enough to tap "Keep" or "Replace" while the first one waits. */
private const val UNIQUE_DELAY_SECONDS = 20
private const val ONLINE_DELAY_SECONDS = 30

/** The cleanup's run now, next to the periodic one: a different name, so the periodic one keeps its schedule. */
internal const val CLEANUP_NOW_KEY = "now"

/** [replacing]: unique work was waiting or running when it was tapped. */
internal fun EmptyResult<BackgroundTasksError>.toEvent(
    task: DemoTask,
    policy: UniquePolicy,
    replacing: Boolean,
): TaskEventKind = when {
    this is Result.Failure -> TaskEventKind.Refused((error as? BackgroundTasksError.NotScheduled)?.reason ?: BackgroundTasksError.Refusal.Other)
    replacing && policy == UniquePolicy.Keep -> TaskEventKind.KeptExisting
    replacing -> TaskEventKind.Replaced(task.startsIn())
    else -> TaskEventKind.Scheduled(task.startsIn(), needsNetwork = task == DemoTask.WhenOnline)
}

internal fun DemoTaskStatus.isActive() = this == DemoTaskStatus.Pending || this == DemoTaskStatus.Running

internal fun oneTime(
    task: DemoTask,
    policy: ExistingTaskPolicy = ExistingTaskPolicy.Keep,
    constraints: TaskConstraints = TaskConstraints.None,
) = OneTimeTask(
    DemoTasks.OneTime,
    DemoPayload(task.name),
    uniqueKey = task.name.lowercase(),
    policy = policy,
    constraints = constraints,
    initialDelay = task.startsIn(),
)

/** How long a run waits before it can start: long enough to tap unique work again, or to go offline. */
internal fun DemoTask.startsIn(): Duration = when (this) {
    DemoTask.Unique -> UNIQUE_DELAY_SECONDS.seconds
    DemoTask.WhenOnline -> ONLINE_DELAY_SECONDS.seconds
    DemoTask.Once, DemoTask.Flaky, DemoTask.Broken, DemoTask.Timer, DemoTask.Cleanup -> Duration.ZERO
}

/** The unique name each task is scheduled and observed under. */
internal fun DemoTask.uniqueName(): Pair<TaskType, String?> = when (this) {
    DemoTask.Once, DemoTask.Unique, DemoTask.WhenOnline -> DemoTasks.OneTime.type to name.lowercase()
    DemoTask.Flaky -> DemoTasks.Flaky.type to null
    DemoTask.Broken -> DemoTasks.Broken.type to null
    DemoTask.Timer -> DemoTasks.Timer.type to null
    DemoTask.Cleanup -> DemoTasks.Cleanup.type to null
}

internal fun UniquePolicy.toTaskPolicy(): ExistingTaskPolicy = when (this) {
    UniquePolicy.Keep -> ExistingTaskPolicy.Keep
    UniquePolicy.Replace -> ExistingTaskPolicy.Replace
}