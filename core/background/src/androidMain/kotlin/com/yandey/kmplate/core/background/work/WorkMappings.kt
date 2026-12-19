package com.yandey.kmplate.core.background.work

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import com.yandey.kmplate.core.background.Backoff
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NetworkRequirement
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.background.TaskType
import kotlin.time.toJavaDuration

internal fun OneTimeTask<*>.toWorkRequest(payloadJson: String): OneTimeWorkRequest = OneTimeWorkRequestBuilder<TaskWorker>()
    .setInputData(inputData(definition.type, payloadJson))
    .setConstraints(constraints.toWorkConstraints())
    .setBackoffCriteria(definition.retry.toBackoffPolicy(), definition.retry.initialDelay.toJavaDuration())
    .setInitialDelay(initialDelay.toJavaDuration())
    .tagged(definition)
    .build()

internal fun PeriodicTask.toWorkRequest(payloadJson: String): PeriodicWorkRequest = PeriodicWorkRequestBuilder<TaskWorker>(every.toJavaDuration())
    .setInputData(inputData(definition.type, payloadJson))
    .setConstraints(constraints.toWorkConstraints())
    .setBackoffCriteria(definition.retry.toBackoffPolicy(), definition.retry.initialDelay.toJavaDuration())
    .tagged(definition)
    .build()

internal fun TaskConstraints.toWorkConstraints(): Constraints = Constraints.Builder()
    .setRequiredNetworkType(network.toNetworkType())
    .setRequiresCharging(requiresCharging)
    .setRequiresBatteryNotLow(batteryNotLow)
    .setRequiresStorageNotLow(storageNotLow)
    .build()

internal fun NetworkRequirement.toNetworkType(): NetworkType = when (this) {
    NetworkRequirement.None -> NetworkType.NOT_REQUIRED
    NetworkRequirement.Connected -> NetworkType.CONNECTED
    NetworkRequirement.Unmetered -> NetworkType.UNMETERED
}

internal fun RetryPolicy.toBackoffPolicy(): BackoffPolicy = when (backoff) {
    Backoff.Linear -> BackoffPolicy.LINEAR
    Backoff.Exponential -> BackoffPolicy.EXPONENTIAL
}

internal fun ExistingTaskPolicy.toWorkPolicy(): ExistingWorkPolicy = when (this) {
    ExistingTaskPolicy.Keep -> ExistingWorkPolicy.KEEP
    ExistingTaskPolicy.Replace -> ExistingWorkPolicy.REPLACE
}

/** Periodic tasks are scheduled again at every launch: UPDATE keeps the running one and applies a changed interval. */
internal val PERIODIC_POLICY: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE

/** The status of the newest work under one unique name. */
internal fun List<WorkInfo>.toTaskStatus(): TaskStatus = lastOrNull()?.state?.toTaskStatus() ?: TaskStatus.NotScheduled

internal fun WorkInfo.State.toTaskStatus(): TaskStatus = when (this) {
    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> TaskStatus.Pending
    WorkInfo.State.RUNNING -> TaskStatus.Running
    WorkInfo.State.SUCCEEDED -> TaskStatus.Succeeded
    WorkInfo.State.FAILED -> TaskStatus.Failed
    WorkInfo.State.CANCELLED -> TaskStatus.Cancelled
}

private fun inputData(type: TaskType, payloadJson: String): Data = Data.Builder().putString(WorkNames.KEY_TYPE, type.value).putString(WorkNames.KEY_PAYLOAD, payloadJson).build()

private fun <B : androidx.work.WorkRequest.Builder<B, *>> B.tagged(definition: TaskDefinition<*>): B = addTag(WorkNames.APP_TAG).addTag(definition.type.value)