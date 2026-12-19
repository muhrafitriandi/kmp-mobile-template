package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTaskRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTimerRunLocalDataSource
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
    private val log = FakeTaskRunLocalDataSource()
    private fun attempt(n: Int) = TaskContext(attempt = n, runId = "run-$n")

    @Test
    fun theOneTimeHandlerRecordsTheTaskItsPayloadNames() = runTest {
        OneTimeDemoHandler(log).run(DemoPayload("Unique"), attempt(1)) shouldBe TaskOutcome.Success

        log.recorded() shouldContainExactly listOf(Triple("Unique", 1, "succeeded"))
    }

    @Test
    fun anUnknownPayloadFailsWithoutARow() = runTest {
        OneTimeDemoHandler(log).run(DemoPayload("Gone"), attempt(1)) shouldBe TaskOutcome.Failure("unknown task Gone")

        log.recorded() shouldBe emptyList()
    }

    @Test
    fun theFlakyTaskRetriesTwiceThenSucceeds() = runTest {
        val handler = FlakyDemoHandler(log)

        (1..3).map { handler.run(NoPayload, attempt(it)) } shouldContainExactly
            listOf(TaskOutcome.Retry("flaky on purpose"), TaskOutcome.Retry("flaky on purpose"), TaskOutcome.Success)
        log.recorded().map { it.third } shouldContainExactly listOf("retried", "retried", "succeeded")
    }

    @Test
    fun theBrokenTaskFailsForGood() = runTest {
        BrokenDemoHandler(log).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Failure("broken on purpose")

        log.recorded() shouldContainExactly listOf(Triple("Broken", 1, "failed"))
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
        log.recorded() shouldContainExactly listOf(Triple("Timer", 1, "succeeded"))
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
        log.recorded() shouldContainExactly listOf(Triple("Timer", 2, "cancelled"))
    }

    @Test
    fun aTimerThatCantBeSaved_isRetried_withoutCounting() = runTest {
        val timer = FakeTimerRunLocalDataSource().apply { failure = DataError.Local.DISK_FULL }

        TimerDemoHandler(log, timer).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Retry("timer not saved: DISK_FULL")

        testScheduler.currentTime shouldBe 0
        log.recorded() shouldContainExactly listOf(Triple("Timer", 1, "retried"))
    }

    @Test
    fun theCleanupKeepsAWeek() = runTest {
        val clock = TestClock()

        CleanupDemoHandler(log, clock).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Success

        log.prunedBefore shouldBe clock.now() - 7.days
        log.recorded() shouldContainExactly listOf(Triple("Cleanup", 1, "succeeded"))
    }

    @Test
    fun theCleanupIsDeclaredDaily() {
        val task = demoCleanupTask()

        task.definition shouldBe DemoTasks.Cleanup
        task.every shouldBe 1.days
    }
}