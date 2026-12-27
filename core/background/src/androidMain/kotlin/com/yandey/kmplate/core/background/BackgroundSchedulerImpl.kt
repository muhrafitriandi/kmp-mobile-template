package com.yandey.kmplate.core.background

import androidx.work.Operation
import androidx.work.await
import com.yandey.kmplate.core.background.work.AppWorkManager
import com.yandey.kmplate.core.background.work.PERIODIC_POLICY
import com.yandey.kmplate.core.background.work.WorkNames
import com.yandey.kmplate.core.background.work.toTaskStatus
import com.yandey.kmplate.core.background.work.toWorkPolicy
import com.yandey.kmplate.core.background.work.toWorkRequest
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.common.result.flatMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/** [BackgroundScheduler] on WorkManager (ADR 0017): one unique work name per task, tagged so [cancelAll] stays ours. */
@Single
internal class BackgroundSchedulerImpl(private val workManager: AppWorkManager) :
    BackgroundScheduler,
    PeriodicScheduler {
    override suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError> = request.definition.encode(request.payload).flatMap { json ->
        platformCall {
            workManager.instance.enqueueUniqueWork(
                WorkNames.unique(request.definition.type, request.uniqueKey),
                request.policy.toWorkPolicy(),
                request.toWorkRequest(json),
            )
        }
    }

    override suspend fun schedule(task: PeriodicTask): EmptyResult<ScheduleError> = task.definition.encode(NoPayload).flatMap { json ->
        platformCall {
            workManager.instance.enqueueUniquePeriodicWork(WorkNames.unique(task.definition.type, null), PERIODIC_POLICY, task.toWorkRequest(json))
        }
    }

    override suspend fun cancel(type: TaskType, uniqueKey: String?): EmptyResult<ScheduleError> =
        platformCall { workManager.instance.cancelUniqueWork(WorkNames.unique(type, uniqueKey)) }

    override suspend fun cancelAll(): EmptyResult<ScheduleError> = platformCall { workManager.instance.cancelAllWorkByTag(WorkNames.APP_TAG) }

    /** Removes finished and cancelled work, with its input and its status. */
    suspend fun forgetFinished(): EmptyResult<ScheduleError> = platformCall { workManager.instance.pruneWork() }

    override fun observe(type: TaskType, uniqueKey: String?): Flow<TaskStatus> = workManager.instance
        .getWorkInfosForUniqueWorkFlow(WorkNames.unique(type, uniqueKey))
        .map { it.toTaskStatus() }
        .distinctUntilChanged()

    /** Waits until WorkManager stored the request; its exceptions (a full database, a bad request) become [ScheduleError.Platform]. */
    @Suppress("TooGenericExceptionCaught") // the platform boundary: WorkManager reports storage failures as any exception
    private suspend fun platformCall(call: () -> Operation): EmptyResult<ScheduleError> = try {
        call().await()
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        UnexpectedFailures.report(e)
        Result.Failure(ScheduleError.Platform(e.message ?: e::class.simpleName.orEmpty()))
    }.asEmptyResult()
}