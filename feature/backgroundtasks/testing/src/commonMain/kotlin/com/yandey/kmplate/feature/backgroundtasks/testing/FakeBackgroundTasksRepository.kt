package com.yandey.kmplate.feature.backgroundtasks.testing

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [BackgroundTasksRepository]. Set [events], [timer] and [statuses] to drive observers and [nextResult] to fail
 * commands. Records every command in [calls], e.g. `run Unique Replace`, `cancel Timer`, `clearHistory`.
 */
class FakeBackgroundTasksRepository : BackgroundTasksRepository {
    /** Every task's events, newest first; a task without an entry has none. */
    val events = MutableStateFlow<Map<DemoTask, List<TaskEvent>>>(emptyMap())
    val timer = MutableStateFlow<TimerRun?>(null)
    val statuses = MutableStateFlow(DemoTask.entries.associateWith { DemoTaskStatus.Idle })
    var nextResult: EmptyResult<BackgroundTasksError> = Result.Success(Unit)
    val calls = mutableListOf<String>()

    override fun observeEvents(task: DemoTask): Flow<List<TaskEvent>> = events.map { it[task].orEmpty() }

    override fun observeStatus(task: DemoTask): Flow<DemoTaskStatus> = statuses.map { it.getValue(task) }

    override fun observeTimer(): Flow<TimerRun?> = timer

    override suspend fun run(task: DemoTask, policy: UniquePolicy) = command("run $task $policy")

    override suspend fun cancel(task: DemoTask) = command("cancel $task")

    override suspend fun clearHistory() = command("clearHistory")

    fun setStatus(task: DemoTask, status: DemoTaskStatus) {
        statuses.value += task to status
    }

    private fun command(name: String): EmptyResult<BackgroundTasksError> {
        calls += name
        return nextResult
    }
}