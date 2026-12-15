package com.yandey.kmplate.feature.backgroundtasks.data.background

import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTaskRunLocalDataSource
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
    fun theLongTaskRecordsACancellation() = runTest {
        val run = async { LongDemoHandler(log).run(NoPayload, attempt(2)) }
        advanceTimeBy(30.seconds)
        run.cancel()
        runCurrent()

        log.recorded() shouldContainExactly listOf(Triple("Long", 2, "cancelled"))
    }

    @Test
    fun theLongTaskSucceedsAfterAMinute() = runTest {
        LongDemoHandler(log).run(NoPayload, attempt(1)) shouldBe TaskOutcome.Success

        testScheduler.currentTime shouldBe 1.minutes.inWholeMilliseconds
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