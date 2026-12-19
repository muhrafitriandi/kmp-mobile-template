package com.yandey.kmplate.core.testing.background

import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * A [BackgroundScheduler] for repository, ViewModel and feature tests. It keeps unique work and statuses the way the
 * platforms do, records every accepted request in [enqueued], and runs nothing until [runPending], which runs each
 * pending task once through [runner] (the real `TaskRunner` over the handlers under test).
 */
class FakeBackgroundScheduler(private val runner: TaskRunner? = null) : BackgroundScheduler {
    private val pending = linkedMapOf<String, Queued>()
    private val statuses = MutableStateFlow<Map<String, TaskStatus>>(emptyMap())
    private var runs = 0

    /** Every request the scheduler accepted, in order. */
    val enqueued: MutableList<OneTimeTask<*>> = mutableListOf()

    /** When set, every call fails with it, as the platform would. */
    var failWith: ScheduleError? = null

    override suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError> {
        failWith?.let { return Result.Failure(it) }
        return request.definition.encode(request.payload).map { payload -> accept(request, payload) }
    }

    private fun accept(request: OneTimeTask<*>, payload: String) {
        val name = uniqueName(request.definition.type, request.uniqueKey)
        if (request.policy == ExistingTaskPolicy.Keep && name in pending) return
        pending[name] = Queued(request.definition.type, payload, attempt = 1)
        enqueued += request
        setStatus(name, TaskStatus.Pending)
    }

    override suspend fun cancel(type: TaskType, uniqueKey: String?): EmptyResult<ScheduleError> {
        failWith?.let { return Result.Failure(it) }
        val name = uniqueName(type, uniqueKey)
        if (pending.remove(name) != null) setStatus(name, TaskStatus.Cancelled)
        return Result.Success(Unit)
    }

    override suspend fun cancelAll(): EmptyResult<ScheduleError> {
        failWith?.let { return Result.Failure(it) }
        pending.keys.toList().forEach { setStatus(it, TaskStatus.Cancelled) }
        pending.clear()
        return Result.Success(Unit)
    }

    override fun observe(type: TaskType, uniqueKey: String?): Flow<TaskStatus> = statuses.map { it[uniqueName(type, uniqueKey)] ?: TaskStatus.NotScheduled }.distinctUntilChanged()

    /**
     * Runs every pending task once, in the order they were scheduled, and returns their outcomes. A retry stays pending
     * with the next attempt number; success and failure end it.
     */
    suspend fun runPending(): List<TaskOutcome> {
        val runner = checkNotNull(runner) { "FakeBackgroundScheduler(runner = …) is needed to run tasks" }
        // A snapshot of pairs, not entries: on Kotlin/Native an entry read after the map changed throws.
        return pending.map { it.key to it.value }.map { (name, queued) ->
            setStatus(name, TaskStatus.Running)
            val outcome = runner.run(queued.type, queued.payload, TaskContext(queued.attempt, runId = "fake-run-${++runs}"))
            when (outcome) {
                TaskOutcome.Success -> finish(name, TaskStatus.Succeeded)

                is TaskOutcome.Failure -> finish(name, TaskStatus.Failed)

                is TaskOutcome.Retry -> {
                    pending[name] = queued.copy(attempt = queued.attempt + 1)
                    setStatus(name, TaskStatus.Pending)
                }
            }
            outcome
        }
    }

    private fun finish(name: String, status: TaskStatus) {
        pending.remove(name)
        setStatus(name, status)
    }

    private fun setStatus(name: String, status: TaskStatus) = statuses.update { it + (name to status) }

    private fun uniqueName(type: TaskType, uniqueKey: String?) = if (uniqueKey == null) type.value else "$type:$uniqueKey"

    private data class Queued(
        val type: TaskType,
        val payload: String,
        val attempt: Int,
    )
}