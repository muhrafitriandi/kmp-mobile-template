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
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTaskEventLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.FakeTimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.background.BrokenDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.CleanupDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoPayload
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import com.yandey.kmplate.feature.backgroundtasks.data.background.FlakyDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.OneTimeDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.data.background.TimerDemoHandler
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.Refusal
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Started
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind.Succeeded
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
    private val log = FakeTaskEventLocalDataSource()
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
    fun schedulingIsRecorded_withWhenItCanStartAndWhatItWaitsFor() = runTest {
        repository.run(DemoTask.Once)
        repository.run(DemoTask.Unique)
        repository.run(DemoTask.WhenOnline)

        log.kinds(DemoTask.Once) shouldContainExactly listOf(TaskEventKind.Scheduled(0.seconds))
        log.kinds(DemoTask.Unique) shouldContainExactly listOf(TaskEventKind.Scheduled(20.seconds))
        log.kinds(DemoTask.WhenOnline) shouldContainExactly listOf(TaskEventKind.Scheduled(30.seconds, needsNetwork = true))
    }

    @Test
    fun theUniqueTaskKeepsOrReplaces() = runTest {
        repository.run(DemoTask.Unique, UniquePolicy.Keep)
        repository.run(DemoTask.Unique, UniquePolicy.Keep)
        repository.run(DemoTask.Unique, UniquePolicy.Replace)

        scheduler.enqueued.map { it.policy } shouldContainExactly listOf(ExistingTaskPolicy.Keep, ExistingTaskPolicy.Replace)
        log.kinds(DemoTask.Unique) shouldContainExactly
            listOf(TaskEventKind.Scheduled(20.seconds), TaskEventKind.KeptExisting, TaskEventKind.Replaced(20.seconds))
    }

    @Test
    fun uniqueWorkTappedAfterItRan_isScheduledAgain_notKept() = runTest {
        repository.run(DemoTask.Unique)
        scheduler.runPending()

        repository.run(DemoTask.Unique, UniquePolicy.Keep)

        log.kinds(DemoTask.Unique).last() shouldBe TaskEventKind.Scheduled(20.seconds)
    }

    @Test
    fun eventsAndStatusesComeFromTheRepositoryTheHandlersAndTheScheduler() = runTest {
        repository.run(DemoTask.Flaky)
        repository.observeStatus(DemoTask.Flaky).first() shouldBe DemoTaskStatus.Pending

        repeat(3) { scheduler.runPending() }

        repository.observeStatus(DemoTask.Flaky).first() shouldBe DemoTaskStatus.Succeeded
        repository.observeEvents(DemoTask.Flaky).first().map { it.kind } shouldContainExactly listOf(
            Succeeded(3),
            Started(3),
            TaskEventKind.Retrying(2, nextIn = 20.seconds),
            Started(2),
            TaskEventKind.Retrying(1, nextIn = 10.seconds),
            Started(1),
            TaskEventKind.Scheduled(0.seconds),
        )
        repository.observeEvents(DemoTask.Once).first() shouldBe emptyList()
        repository.observeStatus(DemoTask.Once).first() shouldBe DemoTaskStatus.Idle
    }

    @Test
    fun cancelReachesTheScheduler_andIsRecorded() = runTest {
        repository.run(DemoTask.Timer)

        repository.cancel(DemoTask.Timer) shouldBe Result.Success(Unit)

        repository.observeStatus(DemoTask.Timer).first() shouldBe DemoTaskStatus.Cancelled
        log.kinds(DemoTask.Timer) shouldContainExactly listOf(TaskEventKind.Scheduled(0.seconds), TaskEventKind.CancelRequested)
    }

    @Test
    fun aRefusalIsNotScheduled() = runTest {
        scheduler.failWith = ScheduleError.NotPermitted
        repository.run(DemoTask.Once) shouldBe Result.Failure(BackgroundTasksError.NotScheduled(Refusal.NotPermitted))
        log.kinds(DemoTask.Once) shouldContainExactly listOf(TaskEventKind.Refused(Refusal.NotPermitted))

        scheduler.failWith = ScheduleError.Platform("boom")
        repository.cancel(DemoTask.Once) shouldBe Result.Failure(BackgroundTasksError.NotScheduled(Refusal.Other))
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
    fun clearingTheHistoryForgetsTheEventsAndTheTimer_andAFailureIsADataError() = runTest {
        log.record(DemoTask.Once, Started(1))
        timer.start("run-1", attempt = 1, totalSeconds = 60)
        repository.clearHistory() shouldBe Result.Success(Unit)
        repository.observeEvents(DemoTask.Once).first() shouldBe emptyList()
        repository.observeTimer().first() shouldBe null

        log.failure = DataError.Local.DISK_FULL
        repository.clearHistory() shouldBe Result.Failure(BackgroundTasksError.Data(DataError.Local.DISK_FULL))
    }

    private object NoCrashes : CrashReporter {
        override fun recordException(throwable: Throwable) = Unit

        override fun log(message: String) = Unit

        override fun setUserId(userId: String?) = Unit
    }
}