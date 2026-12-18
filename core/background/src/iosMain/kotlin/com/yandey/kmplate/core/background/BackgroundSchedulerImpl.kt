package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.background.queue.TaskQueueScheduler
import com.yandey.kmplate.core.common.result.EmptyResult
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/**
 * [BackgroundScheduler] on `BGTaskScheduler` (ADR 0017): tasks wait in the app's own queue and run in two system
 * windows. Nothing is guaranteed: no run after a force-quit, none while Background App Refresh is off (kmp-background-work).
 */
@Single
internal class BackgroundSchedulerImpl(private val queue: TaskQueueScheduler) :
    BackgroundScheduler,
    PeriodicScheduler {
    override suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError> = queue.enqueue(request)

    override suspend fun schedule(task: PeriodicTask): EmptyResult<ScheduleError> = queue.schedule(task)

    override suspend fun cancel(type: TaskType, uniqueKey: String?): EmptyResult<ScheduleError> = queue.cancel(type, uniqueKey)

    override suspend fun cancelAll(): EmptyResult<ScheduleError> = queue.cancelAll()

    override fun observe(type: TaskType, uniqueKey: String?): Flow<TaskStatus> = queue.observe(type, uniqueKey)
}