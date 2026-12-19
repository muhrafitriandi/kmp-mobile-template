package com.yandey.kmplate.core.background

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class FakeBackgroundSchedulerTest {
    private val scheduler = FakeBackgroundScheduler(testRunner())

    @Test
    fun uniqueWork_keepsThePendingTask_orReplacesIt() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("1")))
        scheduler.enqueue(OneTimeTask(item, ItemPayload("2")))
        scheduler.enqueued shouldHaveSize 1

        scheduler.enqueue(OneTimeTask(item, ItemPayload("3"), policy = ExistingTaskPolicy.Replace))
        scheduler.enqueue(OneTimeTask(item, ItemPayload("4"), uniqueKey = "other"))

        scheduler.enqueued.map { (it.payload as ItemPayload).id } shouldBe listOf("1", "3", "4")
        scheduler.runPending() shouldHaveSize 2
    }

    @Test
    fun aRetry_staysPending_withTheNextAttempt_untilItGivesUp() = runTest {
        scheduler.enqueue(OneTimeTask(retrying, NoPayload))

        scheduler.observe(retrying.type).test {
            awaitItem() shouldBe TaskStatus.Pending
            scheduler.runPending() shouldBe listOf(TaskOutcome.Retry("flaky"))
            awaitItem() shouldBe TaskStatus.Running
            awaitItem() shouldBe TaskStatus.Pending
            scheduler.runPending()
            skipItems(2)
            scheduler.runPending().single().shouldBeInstanceOf<TaskOutcome.Failure>()
            awaitItem() shouldBe TaskStatus.Running
            awaitItem() shouldBe TaskStatus.Failed
        }
    }

    @Test
    fun cancel_endsAPendingTask() = runTest {
        scheduler.enqueue(OneTimeTask(succeeding, NoPayload))
        scheduler.cancel(succeeding.type)

        scheduler.observe(succeeding.type).test { awaitItem() shouldBe TaskStatus.Cancelled }
        scheduler.runPending() shouldBe emptyList()
    }

    @Test
    fun aPlatformError_and_aTooLargePayload_areTypedFailures() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("x", note = "x".repeat(MAX_PAYLOAD_BYTES)))) shouldBe Result.Failure(ScheduleError.PayloadTooLarge)

        scheduler.failWith = ScheduleError.NotPermitted

        scheduler.enqueue(OneTimeTask(succeeding, NoPayload)) shouldBe Result.Failure(ScheduleError.NotPermitted)
        scheduler.observe(succeeding.type).test { awaitItem() shouldBe TaskStatus.NotScheduled }
    }
}