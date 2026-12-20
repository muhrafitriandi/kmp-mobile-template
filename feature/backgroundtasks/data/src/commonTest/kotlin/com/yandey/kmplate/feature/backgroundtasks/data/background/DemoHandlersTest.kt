package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.RetryPolicy
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTaskEventLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.di.demoCleanupTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Cancelled
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Failed
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Pruned
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Retrying
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Started
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Succeeded
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DemoHandlersTest {
    private val log = FakeTaskEventLocalDataSource()
    private fun attempt(n: Int) = TaskContext(attempt = n, runId = "run-$n")

    @Test
    fun theOneTimeHandlerRecordsTheTaskItsPayloadNames() = runTest {
        OneTimeDemoHandler(log).run(DemoPayload("Unique"), attempt(1)) shouldBe TaskOutcome.Success

        log.kinds(DemoTask.Unique) shouldContainExactly listOf(Started(1), Succeeded(1))
    }

    @Test
    fun anUnknownPayloadFailsWithoutARow() = runTest {
        OneTimeDemoHandler(log).run(DemoPayload("Gone"), attempt(1)) shouldBe TaskOutcome.Failure("unknown task Gone")

        log.rows.value shouldBe emptyList()
    }

    @Test
    fun theFlakyTaskRetriesTwiceThenSucceeds_sayingWhenTheNextAttemptCanStart() = runTest {
        val handler = FlakyDemoHandler(log)

        (1..3).map { handler.run(NoPayload, attempt(it)) } shouldContainExactly
            listOf(TaskOutcome.Retry("flaky on purpose"), TaskOutcome.Retry("flaky on purpose"), TaskOutcome.Success)
        log.kinds(DemoTask.Flaky) shouldContainExactly
            listOf(Started(1), Retrying(1, nextIn = 10.seconds), Started(2), Retrying(2, nextIn = 20.seconds), Started(3), Succeeded(3))
    }

    @Test
    fun aRetryOnTheLastAttemptIsRecordedAsGivingUp() = runTest {
        // The runner turns this retry into a failure: attempt 2 is the policy's last.
        log.tracing(DemoTask.Flaky, RetryPolicy(maxAttempts = 2), attempt(2)) { TaskOutcome.Retry("again") }

        log.kinds(DemoTask.Flaky) shouldContainExactly listOf(Started(2), Failed(2, gaveUp = true))
    }

    @Test
    fun theBrokenTaskFailsForGood() = runTest {
        BrokenDemoHandler(log).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Failure("broken on purpose")

        log.kinds(DemoTask.Broken) shouldContainExactly listOf(Started(1), Failed(1))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theTimerSavesEachSecondAsItCounts() = runTest {
        val timer = FakeTimerRunLocalDataSource { testScheduler.currentTime }
        val run = async { TimerDemoHandler(log, timer).run(NoPayload, attempt(1)) }

        advanceTimeBy(10.seconds)
        runCurrent()

        timer.row.value!!.run {
            runId shouldBe "run-1"
            elapsedSeconds shouldBe 10
            totalSeconds shouldBe 60
            lastBeatAtMillis - startedAtMillis shouldBe 10.seconds.inWholeMilliseconds
            ended shouldBe null
        }
        run.cancel()
    }

    @Test
    fun theTimerCountsToAMinute_thenFinishes() = runTest {
        val timer = FakeTimerRunLocalDataSource { testScheduler.currentTime }

        TimerDemoHandler(log, timer).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Success

        testScheduler.currentTime shouldBe 1.minutes.inWholeMilliseconds
        timer.row.value!!.elapsedSeconds shouldBe 60
        timer.row.value!!.ended shouldBe "finished"
        log.kinds(DemoTask.Timer) shouldContainExactly listOf(Started(1), Succeeded(1))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aCancelledTimerStopsWhereItWas_andSaysSo() = runTest {
        val timer = FakeTimerRunLocalDataSource { testScheduler.currentTime }
        val run = async { TimerDemoHandler(log, timer).run(NoPayload, attempt(2)) }
        advanceTimeBy(30.seconds)
        runCurrent()

        run.cancel()
        runCurrent()

        timer.row.value!!.elapsedSeconds shouldBe 30
        timer.row.value!!.ended shouldBe "cancelled"
        log.kinds(DemoTask.Timer) shouldContainExactly listOf(Started(2), Cancelled(2))
    }

    @Test
    fun aTimerThatCantBeSaved_isRetried_withoutCounting() = runTest {
        val timer = FakeTimerRunLocalDataSource().apply { failure = DataError.Local.DISK_FULL }

        TimerDemoHandler(log, timer).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Retry("timer not saved: DISK_FULL")

        testScheduler.currentTime shouldBe 0
        log.kinds(DemoTask.Timer) shouldContainExactly listOf(Started(1), Retrying(1, nextIn = 30.seconds))
    }

    @Test
    fun theCleanupKeepsAWeek_andSaysHowManyEventsWent() = runTest {
        val clock = TestClock()
        log.prunedCount = 4

        CleanupDemoHandler(log, clock).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Success

        log.prunedBefore shouldBe clock.now() - 7.days
        log.kinds(DemoTask.Cleanup) shouldContainExactly listOf(Started(1), Pruned(1, count = 4), Succeeded(1))
    }

    @Test
    fun aCleanupThatCantPrune_isRetried() = runTest {
        log.failure = DataError.Local.DISK_FULL

        CleanupDemoHandler(log, TestClock()).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Retry("events not pruned: DISK_FULL")
    }

    @Test
    fun theCleanupIsDeclaredDaily() {
        val task = demoCleanupTask()

        task.definition shouldBe DemoTasks.Cleanup
        task.every shouldBe 1.days
    }
}