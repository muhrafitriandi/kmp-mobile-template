package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// The stored kinds. Persisted: never rename one, add a new one instead.
private const val SCHEDULED = "scheduled"
private const val KEPT = "kept"
private const val REPLACED = "replaced"
private const val REFUSED = "refused"
private const val CANCEL_REQUESTED = "cancel_requested"
private const val STARTED = "started"
private const val SUCCEEDED = "succeeded"
private const val RETRYING = "retrying"
private const val FAILED = "failed"
private const val GAVE_UP = "gave_up"
private const val CANCELLED = "cancelled"
private const val PRUNED = "pruned"
private const val NEEDS_NETWORK = "network"

internal fun TaskEventKind.toEntity(task: DemoTask, at: Instant): TaskEventEntity {
    fun row(
        kind: String,
        attempt: Int? = null,
        amount: Long? = null,
        detail: String? = null,
    ) = TaskEventEntity(task = task.name, kind = kind, attempt = attempt, amount = amount, detail = detail, atMillis = at.toEpochMilliseconds())

    return when (this) {
        is TaskEventKind.Scheduled -> row(SCHEDULED, amount = startsIn.inWholeSeconds, detail = NEEDS_NETWORK.takeIf { needsNetwork })
        TaskEventKind.KeptExisting -> row(KEPT)
        is TaskEventKind.Replaced -> row(REPLACED, amount = startsIn.inWholeSeconds)
        is TaskEventKind.Refused -> row(REFUSED, detail = reason.toColumn())
        TaskEventKind.CancelRequested -> row(CANCEL_REQUESTED)
        is TaskEventKind.Started -> row(STARTED, attempt)
        is TaskEventKind.Succeeded -> row(SUCCEEDED, attempt)
        is TaskEventKind.Retrying -> row(RETRYING, attempt, amount = nextIn.inWholeSeconds)
        is TaskEventKind.Failed -> row(if (gaveUp) GAVE_UP else FAILED, attempt)
        is TaskEventKind.Cancelled -> row(CANCELLED, attempt)
        is TaskEventKind.Pruned -> row(PRUNED, attempt, amount = count.toLong())
    }
}

/** A row this release can't read (a task, kind or refusal written by another release, or a missing value) is left out. */
internal fun TaskEventEntity.toDomain(): TaskEvent? {
    val task = DemoTask.entries.find { it.name == task }
    val kind = toKind()
    if (task == null || kind == null) return null
    return TaskEvent(id = id, task = task, at = Instant.fromEpochMilliseconds(atMillis), kind = kind)
}

private fun TaskEventEntity.toKind(): TaskEventKind? = when (kind) {
    SCHEDULED -> amount?.let { TaskEventKind.Scheduled(it.seconds, needsNetwork = detail == NEEDS_NETWORK) }
    KEPT -> TaskEventKind.KeptExisting
    REPLACED -> amount?.let { TaskEventKind.Replaced(it.seconds) }
    REFUSED -> BackgroundTasksError.Refusal.entries.find { it.toColumn() == detail }?.let { TaskEventKind.Refused(it) }
    CANCEL_REQUESTED -> TaskEventKind.CancelRequested
    else -> attempt?.let { toAttemptKind(it) }
}

/** The kinds that belong to an attempt. */
private fun TaskEventEntity.toAttemptKind(attempt: Int): TaskEventKind? = when (kind) {
    STARTED -> TaskEventKind.Started(attempt)
    SUCCEEDED -> TaskEventKind.Succeeded(attempt)
    RETRYING -> amount?.let { TaskEventKind.Retrying(attempt, it.seconds) }
    FAILED -> TaskEventKind.Failed(attempt)
    GAVE_UP -> TaskEventKind.Failed(attempt, gaveUp = true)
    CANCELLED -> TaskEventKind.Cancelled(attempt)
    PRUNED -> amount?.let { TaskEventKind.Pruned(attempt, it.toInt()) }
    else -> null
}

private fun BackgroundTasksError.Refusal.toColumn(): String = name.lowercase()