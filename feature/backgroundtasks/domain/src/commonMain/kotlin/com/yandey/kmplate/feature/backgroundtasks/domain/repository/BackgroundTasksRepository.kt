package com.yandey.kmplate.feature.backgroundtasks.domain.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import kotlinx.coroutines.flow.Flow

/** Schedules the sample's tasks and reads what they did. Observing never fails; a command says whether it was accepted. */
interface BackgroundTasksRepository {
    /** The newest runs first. */
    fun observeRuns(): Flow<List<TaskRun>>

    fun observeStatus(task: DemoTask): Flow<DemoTaskStatus>

    /** Schedules [task]. Accepted is not run: the platform decides when. [policy] only matters for [DemoTask.Unique]. */
    suspend fun run(task: DemoTask, policy: UniquePolicy = UniquePolicy.Keep): EmptyResult<BackgroundTasksError>

    /** Cancels [task]. The periodic cleanup comes back at the next launch, where it is declared. */
    suspend fun cancel(task: DemoTask): EmptyResult<BackgroundTasksError>

    suspend fun clearRuns(): EmptyResult<BackgroundTasksError>
}