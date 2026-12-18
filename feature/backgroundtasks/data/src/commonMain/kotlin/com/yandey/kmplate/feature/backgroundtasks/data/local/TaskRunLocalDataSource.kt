package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

internal interface TaskRunLocalDataSource {
    fun observeLatest(): Flow<List<TaskRunLogEntity>>

    /** Adds a run that ended now. */
    suspend fun record(
        task: DemoTask,
        attempt: Int,
        outcome: RunOutcome,
    ): EmptyResult<DataError.Local>

    suspend fun prune(olderThan: Instant): EmptyResult<DataError.Local>

    suspend fun clear(): EmptyResult<DataError.Local>
}