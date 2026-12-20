package com.yandey.kmplate.core.background.queue

import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.ItemPayload
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskBudget
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.background.handler
import com.yandey.kmplate.core.background.item
import com.yandey.kmplate.core.background.testRunner
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.datastore.FakeKeyValueStore
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TaskQueueSchedulerTest {
    private val store = FakeKeyValueStore(TaskQueue())
    private val clock = TestClock()
    private val submitted = mutableListOf<Pair<Window, WindowRequest?>>()
    private var submitResult: EmptyResult<ScheduleError> = Result.Success(Unit)
    private var ids = 0
    private val scheduler = TaskQueueScheduler(
        store = store,
        submitter = { window, request ->
            submitted += window to request
            submitResult
        },
        clock = clock,
        newId = { "id-${++ids}" },
    )
    private val now get() = clock.now().toEpochMilliseconds()

    private val refresh = TaskDefinition(TaskType("test.refresh"), serializer<NoPayload>())
    private val sync = TaskDefinition(TaskType("test.sync"), serializer<NoPayload>(), budget = TaskBudget.Long)

    @Test
    fun enqueueStoresTheTaskAndSubmitsItsWindow() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("42"), uniqueKey = "42", initialDelay = 1.minutes, constraints = TaskConstraints.Connected)) shouldBe
            Result.Success(Unit)

        val task = store.value.value.tasks.single()
        task.name shouldBe "test.item:42"
        task.payloadJson shouldBe """{"id":"42","note":""}"""
        task.network shouldBe true
        submitted shouldContainExactly listOf(
            Window.Refresh to WindowRequest(now + 60_000, network = true, charging = false),
            Window.Processing to null,
        )
        scheduler.observe(item.type, "42").first() shouldBe TaskStatus.Pending
    }

    @Test
    fun aLongTaskAsksForAProcessingWindow() = runTest {
        scheduler.enqueue(OneTimeTask(sync, NoPayload, constraints = TaskConstraints(requiresCharging = true)))

        submitted.last() shouldBe (Window.Processing to WindowRequest(now, network = false, charging = true))
    }

    @Test
    fun aPlatformRefusalIsReturnedAndTheTaskStaysQueued() = runTest {
        submitResult = Result.Failure(ScheduleError.NotPermitted)

        scheduler.enqueue(OneTimeTask(refresh, NoPayload)) shouldBe Result.Failure(ScheduleError.NotPermitted)
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Pending
    }

    @Test
    fun aStoreFailureIsAPlatformError() = runTest {
        store.failure = DataError.Local.DISK_FULL

        scheduler.enqueue(OneTimeTask(refresh, NoPayload)) shouldBe Result.Failure(ScheduleError.Platform("task queue: DISK_FULL"))
        submitted shouldBe emptyList()
    }

    @Test
    fun aWindowRunsDueTasksAndRecordsTheirOutcomes() = runTest {
        val runner = testRunner(listOf(handler(refresh) { TaskOutcome.Success }, handler(item) { TaskOutcome.Failure("bad") }))
        scheduler.enqueue(OneTimeTask(refresh, NoPayload))
        scheduler.enqueue(OneTimeTask(item, ItemPayload("1")))
        scheduler.enqueue(OneTimeTask(refresh, NoPayload, uniqueKey = "later", initialDelay = 1.hours))

        scheduler.runWindow(Window.Refresh, runner) shouldBe false

        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Succeeded
        scheduler.observe(item.type).first() shouldBe TaskStatus.Failed
        scheduler.observe(refresh.type, "later").first() shouldBe TaskStatus.Pending
        submitted.last() shouldBe (Window.Processing to null)
    }

    @Test
    fun aRetryWaitsForItsBackoffWithTheNextAttempt() = runTest {
        val attempts = mutableListOf<Int>()
        val runner = testRunner(listOf(handler(refresh) { TaskOutcome.Retry("offline") }))
        scheduler.enqueue(OneTimeTask(refresh, NoPayload))

        scheduler.runWindow(Window.Refresh, runner)
        val queued = store.value.value.tasks.single()
        attempts += queued.attempt

        attempts shouldContainExactly listOf(2)
        queued.earliestMillis shouldBe now + refresh.retry.delayBefore(2).inWholeMilliseconds
        scheduler.runWindow(Window.Refresh, runner) shouldBe true // nothing due yet
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun anExpiredWindowPutsTheRunningTaskBackWithTheSameAttempt() = runTest {
        val started = CompletableDeferred<Unit>()
        val runner = testRunner(
            listOf(
                handler(refresh) {
                    started.complete(Unit)
                    CompletableDeferred<Unit>().await()
                    TaskOutcome.Success
                },
            ),
        )
        scheduler.enqueue(OneTimeTask(refresh, NoPayload))

        val window = async { scheduler.runWindow(Window.Refresh, runner) }
        started.await()
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Running
        window.cancel()
        runCurrent()

        val task = store.value.value.tasks.single()
        task.running shouldBe false
        task.attempt shouldBe 1
    }

    @Test
    fun recoverReleasesTasksOfADeadProcess() = runTest {
        store.value.value = TaskQueue(listOf(QueuedTask("1", "a", "test.refresh", "{}", 0, running = true)))

        scheduler.recover()

        store.value.value.status("a") shouldBe TaskStatus.Pending
    }

    @Test
    fun aPeriodicTaskIsDueNowAndAgainOnePeriodAfterItsRun() = runTest {
        val runner = testRunner(listOf(handler(refresh) { TaskOutcome.Success }))
        scheduler.schedule(PeriodicTask(refresh, every = 6.hours))
        scheduler.schedule(PeriodicTask(refresh, every = 6.hours))
        store.value.value.tasks.size shouldBe 1

        scheduler.runWindow(Window.Refresh, runner)
        clock.advanceBy(10.seconds)

        store.value.value.tasks.single().earliestMillis shouldBe now - 10_000 + 6.hours.inWholeMilliseconds
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Pending
    }

    @Test
    fun cancelAndCancelAllWithdrawTheWindows() = runTest {
        scheduler.enqueue(OneTimeTask(refresh, NoPayload, uniqueKey = "a"))
        scheduler.enqueue(OneTimeTask(sync, NoPayload, uniqueKey = "b", policy = ExistingTaskPolicy.Replace))

        scheduler.cancel(refresh.type, "a")
        scheduler.observe(refresh.type, "a").first() shouldBe TaskStatus.Cancelled
        submitted.takeLast(2) shouldContainExactly listOf(Window.Refresh to null, Window.Processing to WindowRequest(now, network = false, charging = false))

        scheduler.cancelAll()
        submitted.takeLast(2) shouldContainExactly listOf(Window.Refresh to null, Window.Processing to null)
    }
}