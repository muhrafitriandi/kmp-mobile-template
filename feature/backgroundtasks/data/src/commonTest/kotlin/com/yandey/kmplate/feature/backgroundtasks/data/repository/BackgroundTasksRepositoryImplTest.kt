package com.yandey.kmplate.feature.backgroundtasks.data.repository

import co.touchlab.kermit.Logger
import co.touchlab.kermit.StaticConfig
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NetworkRequirement
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.createTaskRunner
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTaskRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.background.BrokenDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.CleanupDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoPayload
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import com.yandey.kmplate.feature.backgroundtasks.data.background.FlakyDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.OneTimeDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.TimerDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** The repository on the real runner and the handlers, with the platform replaced by `FakeBackgroundScheduler`. */
class BackgroundTasksRepositoryImplTest {
    private val log = FakeTaskRunLocalDataSource()
    private val timer = FakeTimerRunLocalDataSource()
    private val runner = createTaskRunner(
        handlers = listOf(OneTimeDemoHandler(log), FlakyDemoHandler(log), BrokenDemoHandler(log), TimerDemoHandler(log, timer), CleanupDemoHandler(log, TestClock())),
        logger = Logger(StaticConfig()),
        crashReporter = NoCrashes,
        clock = TestClock(),
    )
    private val scheduler = FakeBackgroundScheduler(runner)
    private val repository = BackgroundTasksRepositoryImpl(scheduler, log, timer)

    @Test
    fun eachTaskIsItsOwnUniqueNameWithItsSettings() = runTest {
        DemoTask.entries.forEach { repository.run(it) shouldBe Result.Success(Unit) }

        val requests = scheduler.enqueued.associateBy { it.definition.type to it.uniqueKey }
        requests.getValue(DemoTasks.OneTime.type to "once").initialDelay shouldBe 0.seconds
        requests.getValue(DemoTasks.OneTime.type to "unique").initialDelay shouldBe 20.seconds
        requests.getValue(DemoTasks.OneTime.type to "whenonline").let {
            it.constraints.network shouldBe NetworkRequirement.Connected
            it.initialDelay shouldBe 30.seconds
            it.payload shouldBe DemoPayload("WhenOnline")
        }
        requests.keys.map { it.first } shouldContainExactly
            listOf(
                DemoTasks.OneTime.type,
                DemoTasks.OneTime.type,
                DemoTasks.OneTime.type,
                DemoTasks.Flaky.type,
                DemoTasks.Broken.type,
                DemoTasks.Timer.type,
                DemoTasks.Cleanup.type,
            )
        requests.getValue(DemoTasks.Cleanup.type to "now").definition shouldBe DemoTasks.Cleanup
    }

    @Test
    fun theUniqueTaskKeepsOrReplaces() = runTest {
        repository.run(DemoTask.Unique, UniquePolicy.Keep)
        repository.run(DemoTask.Unique, UniquePolicy.Keep)
        repository.run(DemoTask.Unique, UniquePolicy.Replace)

        scheduler.enqueued.map { it.policy } shouldContainExactly listOf(ExistingTaskPolicy.Keep, ExistingTaskPolicy.Replace)
    }

    @Test
    fun runsAndStatusesComeFromTheHandlersAndTheScheduler() = runTest {
        repository.run(DemoTask.Flaky)
        repository.observeStatus(DemoTask.Flaky).first() shouldBe DemoTaskStatus.Pending

        repeat(3) { scheduler.runPending() }

        repository.observeStatus(DemoTask.Flaky).first() shouldBe DemoTaskStatus.Succeeded
        repository.observeRuns().first().map { it.attempt to it.outcome } shouldContainExactly
            listOf(3 to RunOutcome.Succeeded, 2 to RunOutcome.Retried, 1 to RunOutcome.Retried)
        repository.observeStatus(DemoTask.Once).first() shouldBe DemoTaskStatus.Idle
    }

    @Test
    fun cancelReachesTheScheduler() = runTest {
        repository.run(DemoTask.Timer)

        repository.cancel(DemoTask.Timer) shouldBe Result.Success(Unit)

        repository.observeStatus(DemoTask.Timer).first() shouldBe DemoTaskStatus.Cancelled
    }

    @Test
    fun aRefusalIsNotScheduled() = runTest {
        scheduler.failWith = ScheduleError.NotPermitted
        repository.run(DemoTask.Once) shouldBe Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.NotPermitted))

        scheduler.failWith = ScheduleError.Platform("boom")
        repository.cancel(DemoTask.Once) shouldBe Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.Other))
    }

    @Test
    fun theTimerIsWhatItsHandlerSaved() = runTest {
        repository.observeTimer().first() shouldBe null

        repository.run(DemoTask.Timer)
        scheduler.runPending()

        repository.observeTimer().first()!!.run {
            elapsedSeconds shouldBe DemoTasks.TIMER_SECONDS
            end shouldBe TimerEnd.Finished
        }
    }

    @Test
    fun clearingTheLogEmptiesItAndAFailureIsADataError() = runTest {
        log.record(DemoTask.Once, 1, RunOutcome.Succeeded)
        timer.start("run-1", attempt = 1, totalSeconds = 60)
        repository.clearRuns() shouldBe Result.Success(Unit)
        repository.observeRuns().first() shouldBe emptyList()
        repository.observeTimer().first() shouldBe null

        log.failure = DataError.Local.DISK_FULL
        repository.clearRuns() shouldBe Result.Failure(BackgroundTasksError.Data(DataError.Local.DISK_FULL))
    }

    private object NoCrashes : CrashReporter {
        override fun recordException(throwable: Throwable) = Unit

        override fun log(message: String) = Unit

        override fun setUserId(userId: String?) = Unit
    }
}