package com.yandey.kmplate.feature.backgroundtasks.data

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskEventLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toDomain
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** The events in memory, stored through the real mappers, newest first; [failure] fails every write. */
internal class FakeTaskEventLocalDataSource : TaskEventLocalDataSource {
    val rows = MutableStateFlow<List<TaskEventEntity>>(emptyList())
    var prunedBefore: Instant? = null
    var prunedCount = 0
    var failure: DataError.Local? = null

    override fun observeLatest(task: DemoTask) = rows.map { all -> all.filter { it.task == task.name } }

    override suspend fun record(task: DemoTask, kind: TaskEventKind): EmptyResult<DataError.Local> = write {
        rows.value = listOf(kind.toEntity(task, Instant.fromEpochMilliseconds(0)).copy(id = rows.value.size + 1L)) + rows.value
    }

    override suspend fun prune(olderThan: Instant) = write {
        prunedBefore = olderThan
        prunedCount
    }

    override suspend fun clear() = write { rows.value = emptyList() }

    private fun <T> write(block: () -> T): Result<T, DataError.Local> = failure?.let { Result.Failure(it) } ?: Result.Success(block())

    /** [task]'s events, oldest first. */
    fun kinds(task: DemoTask): List<TaskEventKind> = rows.value.reversed().filter { it.task == task.name }.mapNotNull { it.toDomain()?.kind }
}