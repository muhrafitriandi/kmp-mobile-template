package com.yandey.kmplate.feature.backgroundtasks.domain.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import kotlinx.coroutines.flow.Flow

/** Schedules the sample's tasks and reads what they did. Observing never fails; a command says whether it was accepted. */
interface BackgroundTasksRepository {
    /** What happened to [task], newest first: the last few events only. */
    fun observeEvents(task: DemoTask): Flow<List<TaskEvent>>

    fun observeStatus(task: DemoTask): Flow<DemoTaskStatus>

    /** The [DemoTask.Timer]'s latest attempt as it counts, or null before the first (and after [clearHistory]). */
    fun observeTimer(): Flow<TimerRun?>

    /**
     * Schedules [task] and records what the platform said ([TaskEvent]). Accepted is not run: the platform decides when.
     * [policy] only matters for [DemoTask.Unique].
     */
    suspend fun run(task: DemoTask, policy: UniquePolicy = UniquePolicy.Keep): EmptyResult<BackgroundTasksError>

    /** Cancels [task] and records the request. The periodic cleanup comes back at the next launch, where it is declared. */
    suspend fun cancel(task: DemoTask): EmptyResult<BackgroundTasksError>

    /** Forgets every task's events and the timer. */
    suspend fun clearHistory(): EmptyResult<BackgroundTasksError>
}