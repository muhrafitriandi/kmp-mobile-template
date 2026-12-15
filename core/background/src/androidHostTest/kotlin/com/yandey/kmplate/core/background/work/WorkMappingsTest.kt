package com.yandey.kmplate.core.background.work

import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import com.yandey.kmplate.core.background.Backoff
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NetworkRequirement
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.background.TaskType
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WorkMappingsTest {
    @Test
    fun theUniqueNameIsTheTypeOrTheTypeAndKey() {
        WorkNames.unique(TaskType("articles.refresh"), null) shouldBe "articles.refresh"
        WorkNames.unique(TaskType("orders.upload"), "42") shouldBe "orders.upload:42"
    }

    @Test
    fun networkRequirementsMapOneToOne() {
        NetworkRequirement.entries.associateWith { it.toNetworkType() } shouldBe mapOf(
            NetworkRequirement.None to NetworkType.NOT_REQUIRED,
            NetworkRequirement.Connected to NetworkType.CONNECTED,
            NetworkRequirement.Unmetered to NetworkType.UNMETERED,
        )
    }

    @Test
    fun backoffAndPolicyMapOneToOne() {
        RetryPolicy(backoff = Backoff.Linear).toBackoffPolicy() shouldBe BackoffPolicy.LINEAR
        RetryPolicy(backoff = Backoff.Exponential).toBackoffPolicy() shouldBe BackoffPolicy.EXPONENTIAL
        ExistingTaskPolicy.Keep.toWorkPolicy() shouldBe ExistingWorkPolicy.KEEP
        ExistingTaskPolicy.Replace.toWorkPolicy() shouldBe ExistingWorkPolicy.REPLACE
    }

    @Test
    fun everyWorkStateHasAStatus() {
        WorkInfo.State.entries.associateWith { it.toTaskStatus() } shouldBe mapOf(
            WorkInfo.State.ENQUEUED to TaskStatus.Pending,
            WorkInfo.State.BLOCKED to TaskStatus.Pending,
            WorkInfo.State.RUNNING to TaskStatus.Running,
            WorkInfo.State.SUCCEEDED to TaskStatus.Succeeded,
            WorkInfo.State.FAILED to TaskStatus.Failed,
            WorkInfo.State.CANCELLED to TaskStatus.Cancelled,
        )
    }

    @Test
    fun noWorkIsNotScheduled() {
        emptyList<WorkInfo>().toTaskStatus() shouldBe TaskStatus.NotScheduled
    }

    @Test
    fun outcomesMapToWorkResults() {
        TaskOutcome.Success.toWorkResult() shouldBe ListenableWorker.Result.success()
        TaskOutcome.Retry("later").toWorkResult() shouldBe ListenableWorker.Result.retry()
        TaskOutcome.Failure("no").toWorkResult() shouldBe ListenableWorker.Result.failure()
    }
}