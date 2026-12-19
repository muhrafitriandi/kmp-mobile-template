package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** What happened to each sample task: written by the repository and the handlers, read by the screen. */
internal interface TaskEventLocalDataSource {
    /** [task]'s newest events first: the last few only. */
    fun observeLatest(task: DemoTask): Flow<List<TaskEventEntity>>

    /** Records that [kind] happened to [task] now. */
    suspend fun record(task: DemoTask, kind: TaskEventKind): EmptyResult<DataError.Local>

    /** Removes the events that happened before [olderThan]; returns how many. */
    suspend fun prune(olderThan: Instant): Result<Int, DataError.Local>

    suspend fun clear(): EmptyResult<DataError.Local>
}