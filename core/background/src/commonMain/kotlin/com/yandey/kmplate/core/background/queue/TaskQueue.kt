package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskStatus
import kotlinx.serialization.Serializable

/**
 * The system window a task runs in. iOS has one pending request per identifier, so the app submits two fixed windows
 * and keeps its own queue (ADR 0017): short tasks run in either window, long ones only in [Processing].
 */
internal enum class Window {
    /** `BGAppRefreshTask`: about 30 s, chosen by the system from usage patterns. */
    Refresh,

    /** `BGProcessingTask`: minutes, usually at night while charging; may require network and power. */
    Processing,
}

/**
 * One task waiting in the queue, as persisted. Fields only gain defaults across releases.
 *
 * @property id This enqueue's identity: an outcome for a replaced task is ignored.
 * @property name The unique name, `type` or `type:key`.
 * @property earliestMillis Epoch milliseconds before which it doesn't run.
 * @property long Needs a [Window.Processing] window.
 * @property periodMillis Set for periodic tasks: rescheduled after every run.
 * @property running Claimed by a window that is running now.
 */
@Serializable
internal data class QueuedTask(
    val id: String,
    val name: String,
    val type: String,
    val payloadJson: String,
    val earliestMillis: Long,
    val attempt: Int = 1,
    val long: Boolean = false,
    val network: Boolean = false,
    val charging: Boolean = false,
    val periodMillis: Long? = null,
    val running: Boolean = false,
) {
    fun fitsIn(window: Window): Boolean = window == Window.Processing || !long
}

/** What the next request of a window asks the system for. */
internal data class WindowRequest(
    val earliestMillis: Long,
    val network: Boolean,
    val charging: Boolean,
)

/**
 * The iOS task queue: pending tasks and the last outcome of finished ones. Every operation is pure and returns the next
 * queue, so the store applies it as one atomic update (kmp-background-work, "iOS").
 */
@Serializable
internal data class TaskQueue(
    val tasks: List<QueuedTask> = emptyList(),
    val finished: Map<String, TaskStatus> = emptyMap(),
) {
    fun enqueue(task: QueuedTask, policy: ExistingTaskPolicy): TaskQueue {
        val pending = tasks.any { it.name == task.name }
        return when {
            pending && policy == ExistingTaskPolicy.Keep -> this
            else -> TaskQueue(tasks.filterNot { it.name == task.name } + task, finished - task.name)
        }
    }

    /** Periodic tasks are scheduled at every launch: a pending one keeps its due date unless the interval changed. */
    fun schedulePeriodic(task: QueuedTask): TaskQueue {
        val existing = tasks.find { it.name == task.name }
        return when {
            existing == null -> TaskQueue(tasks + task, finished)
            existing.periodMillis == task.periodMillis && existing.network == task.network && existing.charging == task.charging -> this
            else -> copy(tasks = tasks.map { if (it.name == task.name) task.copy(id = it.id, earliestMillis = it.earliestMillis, running = it.running) else it })
        }
    }

    fun cancel(name: String): TaskQueue = if (tasks.none { it.name == name }) this else TaskQueue(tasks.filterNot { it.name == name }, finished + (name to TaskStatus.Cancelled))

    fun cancelAll(): TaskQueue = TaskQueue(emptyList(), finished + tasks.associate { it.name to TaskStatus.Cancelled })

    fun status(name: String): TaskStatus {
        val task = tasks.find { it.name == name }
        return when {
            task == null -> finished[name] ?: TaskStatus.NotScheduled
            task.running -> TaskStatus.Running
            else -> TaskStatus.Pending
        }
    }

    /** Marks the tasks due in [window] at [nowMillis] as running, earliest first; returns them in that order. */
    fun claim(window: Window, nowMillis: Long): Pair<TaskQueue, List<QueuedTask>> {
        val due = tasks.filter { !it.running && it.fitsIn(window) && it.earliestMillis <= nowMillis }.sortedBy { it.earliestMillis }
        val ids = due.map { it.id }.toSet()
        return copy(tasks = tasks.map { if (it.id in ids) it.copy(running = true) else it }) to due.map { it.copy(running = true) }
    }

    /**
     * Applies the outcome of task [id]. A retry runs again at `now + retryDelay` with the next attempt; a periodic task
     * is due again one period after its run, whatever the outcome. An outcome for a task no longer queued is ignored.
     */
    fun complete(
        id: String,
        outcome: TaskOutcome,
        nowMillis: Long,
        retryDelayMillis: Long,
    ): TaskQueue {
        val task = tasks.find { it.id == id } ?: return this
        val period = task.periodMillis
        val (next, status) = when {
            outcome is TaskOutcome.Retry -> task.copy(attempt = task.attempt + 1, earliestMillis = nowMillis + retryDelayMillis, running = false) to null
            period != null -> task.copy(attempt = 1, earliestMillis = nowMillis + period, running = false) to outcome.toStatus()
            else -> null to outcome.toStatus()
        }
        val others = tasks.filterNot { it.id == id }
        return TaskQueue(
            tasks = if (next == null) others else others + next,
            finished = if (status == null) finished else finished + (task.name to status),
        )
    }

    /** Puts claimed tasks back with the same attempt: the window expired, or the process died while they ran. */
    fun release(ids: Set<String>? = null): TaskQueue = copy(tasks = tasks.map { if (it.running && (ids == null || it.id in ids)) it.copy(running = false) else it })

    /**
     * The next request for [window], or `null` when nothing waits for it: short tasks ask for a refresh window, long ones
     * for a processing window, whose requirements are the union of what they need.
     */
    fun nextRequest(window: Window): WindowRequest? {
        val waiting = tasks.filter { !it.running && it.long == (window == Window.Processing) }
        if (waiting.isEmpty()) return null
        return WindowRequest(
            earliestMillis = waiting.minOf { it.earliestMillis },
            network = waiting.any { it.network },
            charging = waiting.any { it.charging },
        )
    }

    private fun TaskOutcome.toStatus(): TaskStatus = if (this == TaskOutcome.Success) TaskStatus.Succeeded else TaskStatus.Failed
}