package com.yandey.kmplate.feature.backgroundtasks.data

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toColumn
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

/** The log in memory, newest first; [failure] fails every write. */
internal class FakeTaskRunLocalDataSource : TaskRunLocalDataSource {
    val rows = MutableStateFlow<List<TaskRunLogEntity>>(emptyList())
    var prunedBefore: Instant? = null
    var failure: DataError.Local? = null

    override fun observeLatest() = rows

    override suspend fun record(
        task: DemoTask,
        attempt: Int,
        outcome: RunOutcome,
    ): EmptyResult<DataError.Local> = write {
        rows.value = listOf(TaskRunLogEntity(id = rows.value.size + 1L, task = task.name, attempt = attempt, outcome = outcome.toColumn(), finishedAtMillis = 0)) + rows.value
    }

    override suspend fun prune(olderThan: Instant) = write { prunedBefore = olderThan }

    override suspend fun clear() = write { rows.value = emptyList() }

    private fun write(block: () -> Unit): EmptyResult<DataError.Local> = failure?.let { Result.Failure(it) } ?: Result.Success(block())

    fun recorded(): List<Triple<String, Int, String>> = rows.value.reversed().map { Triple(it.task, it.attempt, it.outcome) }
}