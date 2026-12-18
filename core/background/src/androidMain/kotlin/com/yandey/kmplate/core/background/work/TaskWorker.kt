package com.yandey.kmplate.core.background.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.TaskType

/**
 * The one worker class of the app: every task runs through it and [TaskRunner], so WorkManager persists only the type
 * and the payload JSON, never a feature class name.
 */
internal class TaskWorker(
    context: Context,
    parameters: WorkerParameters,
    private val runner: TaskRunner,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val type = inputData.getString(WorkNames.KEY_TYPE)
        val payload = inputData.getString(WorkNames.KEY_PAYLOAD)
        // Missing input: a request written by something else under our worker's name; nothing can run it.
        if (type == null || payload == null) return Result.failure()
        val context = TaskContext(attempt = runAttemptCount + 1, runId = id.toString())
        return runner.run(TaskType(type), payload, context).toWorkResult()
    }
}

internal fun TaskOutcome.toWorkResult(): androidx.work.ListenableWorker.Result = when (this) {
    TaskOutcome.Success -> androidx.work.ListenableWorker.Result.success()
    is TaskOutcome.Retry -> androidx.work.ListenableWorker.Result.retry()
    is TaskOutcome.Failure -> androidx.work.ListenableWorker.Result.failure()
}