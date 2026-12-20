package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.background.NetworkRequirement
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskBudget
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.datastore.KeyValueStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration

/** Asks the system for a window. `null` withdraws the pending request. */
internal fun interface WindowSubmitter {
    fun submit(window: Window, request: WindowRequest?): EmptyResult<ScheduleError>
}

/**
 * The iOS scheduler's logic, in common code so the host tests and Kover see it: the persisted [TaskQueue] is the
 * source of truth, and every change submits both windows again. The platform part is only [WindowSubmitter] and the
 * launch handler that calls [runWindow]. Open for that part alone: iOS binds `IosTaskQueueScheduler`, which only passes
 * its dependencies, so the binding exists on iOS and nowhere else.
 */
internal open class TaskQueueScheduler(
    private val store: KeyValueStore<TaskQueue>,
    private val submitter: WindowSubmitter,
    private val clock: Clock,
    private val newId: () -> String,
) {
    suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError> = request.definition.encode(request.payload).flatMap { json ->
        val task = queuedTask(request.definition.type, request.uniqueKey, json, request.definition.budget, request.constraints, request.initialDelay)
        change { it.enqueue(task, request.policy) }
    }

    suspend fun schedule(periodic: PeriodicTask): EmptyResult<ScheduleError> = periodic.definition.encode(NoPayload).flatMap { json ->
        val task = queuedTask(periodic.definition.type, null, json, periodic.definition.budget, periodic.constraints, Duration.ZERO)
        change { it.schedulePeriodic(task.copy(periodMillis = periodic.every.inWholeMilliseconds)) }
    }

    suspend fun cancel(type: TaskType, uniqueKey: String? = null): EmptyResult<ScheduleError> = change { it.cancel(uniqueName(type, uniqueKey)) }

    suspend fun cancelAll(): EmptyResult<ScheduleError> = change { it.cancelAll() }

    fun observe(type: TaskType, uniqueKey: String? = null): Flow<TaskStatus> {
        val name = uniqueName(type, uniqueKey)
        return store.data.map { it.status(name) }.distinctUntilChanged()
    }

    /** At launch: tasks marked running belong to a process that died, so they wait again with the same attempt. */
    suspend fun recover(): EmptyResult<ScheduleError> = change { it.release() }

    /**
     * Runs the tasks due in [window] one at a time. Cancellation (the window expired) puts the unfinished ones back with
     * the same attempt and is rethrown. Returns whether every task that ran succeeded.
     */
    suspend fun runWindow(window: Window, runner: TaskRunner): Boolean {
        var claimed = emptyList<QueuedTask>()
        change { queue -> queue.claim(window, clock.now().toEpochMilliseconds()).also { claimed = it.second }.first }
        val left = claimed.map { it.id }.toMutableSet()
        var allSucceeded = true
        try {
            for (task in claimed) {
                currentCoroutineContext().ensureActive()
                val outcome = runner.run(TaskType(task.type), task.payloadJson, TaskContext(attempt = task.attempt, runId = task.id))
                val retry = runner.definitions.find { it.type.value == task.type }?.retry ?: RetryPolicy.Default
                change { it.complete(task.id, outcome, clock.now().toEpochMilliseconds(), retry.delayBefore(task.attempt + 1).inWholeMilliseconds) }
                left -= task.id
                allSucceeded = allSucceeded && outcome == TaskOutcome.Success
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { change { it.release(left) } }
            throw e
        }
        return allSucceeded
    }

    /** Applies [transform] atomically, then submits both windows for the queue it wrote. */
    private suspend fun change(transform: (TaskQueue) -> TaskQueue): EmptyResult<ScheduleError> {
        var written = TaskQueue()
        return store
            .update { transform(it).also { next -> written = next } }
            .mapError { ScheduleError.Platform("task queue: $it") }
            .flatMap { submitAll(written) }
    }

    private fun submitAll(queue: TaskQueue): EmptyResult<ScheduleError> {
        val results = Window.entries.map { submitter.submit(it, queue.nextRequest(it)) }
        return results.firstOrNull { it is Result.Failure } ?: Result.Success(Unit)
    }

    private fun queuedTask(
        type: TaskType,
        uniqueKey: String?,
        payloadJson: String,
        budget: TaskBudget,
        constraints: TaskConstraints,
        delay: Duration,
    ) = QueuedTask(
        id = newId(),
        name = uniqueName(type, uniqueKey),
        type = type.value,
        payloadJson = payloadJson,
        earliestMillis = (clock.now() + delay).toEpochMilliseconds(),
        long = budget == TaskBudget.Long,
        // Unmetered can't be expressed on iOS: it is any connection (support matrix).
        network = constraints.network != NetworkRequirement.None,
        charging = constraints.requiresCharging,
    )
}

/** One pending task per type, or per type and key: the same names as on Android. */
internal fun uniqueName(type: TaskType, uniqueKey: String?): String = if (uniqueKey == null) type.value else "$type:$uniqueKey"