package com.yandey.kmplate.core.background

import android.content.Context
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestDriver
import androidx.work.testing.WorkManagerTestInitHelper
import co.touchlab.kermit.Logger
import co.touchlab.kermit.StaticConfig
import com.yandey.kmplate.core.background.work.AppWorkManager
import com.yandey.kmplate.core.background.work.FinishedWorkUserData
import com.yandey.kmplate.core.background.work.TaskWorker
import com.yandey.kmplate.core.background.work.TaskWorkerFactory
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The WorkManager contract of [BackgroundSchedulerImpl], on the synchronous test WorkManager (work-testing). */
class BackgroundSchedulerImplTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val seen = mutableListOf<Pair<Any, TaskContext>>()
    private val outcomes = mutableMapOf<TaskType, TaskOutcome>()

    private val item = TaskDefinition(TaskType("test.item"), serializer<ItemPayload>())
    private val refresh = TaskDefinition(TaskType("test.refresh"), serializer<NoPayload>())

    private val runner = createTaskRunner(
        handlers = listOf(handler(item), handler(refresh)),
        logger = Logger(StaticConfig()),
        crashReporter = FakeCrashReporter(),
        clock = TestClock(),
    )

    private lateinit var scheduler: BackgroundSchedulerImpl
    private lateinit var driver: TestDriver
    private lateinit var workManager: WorkManager

    @BeforeTest
    fun setUp() {
        val configuration = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .setWorkerFactory(TaskWorkerFactory { runner })
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)
        driver = WorkManagerTestInitHelper.getTestDriver(context)!!
        workManager = WorkManager.getInstance(context)
        scheduler = BackgroundSchedulerImpl(AppWorkManager(context, lazyOf(runner)))
    }

    @Test
    fun aTaskRunsItsHandlerWithThePayload() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("42"), uniqueKey = "42")) shouldBe Result.Success(Unit)

        seen.map { it.first } shouldContainExactly listOf(ItemPayload("42"))
        seen.single().second.attempt shouldBe 1
        scheduler.observe(item.type, "42").first() shouldBe TaskStatus.Succeeded
    }

    @Test
    fun aTaskWaitsForItsConstraints() = runTest {
        scheduler.enqueue(OneTimeTask(refresh, NoPayload, constraints = TaskConstraints.Connected))
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Pending
        seen shouldBe emptyList()

        driver.setAllConstraintsMet(workManager.workId(refresh.type.value))

        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Succeeded
    }

    @Test
    fun keepLeavesThePendingTaskAndReplaceCancelsIt() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("first"), uniqueKey = "k", initialDelay = 1.hours))
        val first = workManager.workId("test.item:k")
        scheduler.enqueue(OneTimeTask(item, ItemPayload("second"), uniqueKey = "k", initialDelay = 1.hours))
        workManager.workId("test.item:k") shouldBe first

        scheduler.enqueue(OneTimeTask(item, ItemPayload("third"), uniqueKey = "k", policy = ExistingTaskPolicy.Replace, initialDelay = 1.hours))
        // REPLACE cancels the pending work and prunes it: only the new one is left under the name.
        workManager.getWorkInfosForUniqueWork("test.item:k").get().map { it.id } shouldNotContain first

        driver.setInitialDelayMet(workManager.workId("test.item:k"))
        seen.map { it.first } shouldContainExactly listOf(ItemPayload("third"))
    }

    @Test
    fun aRetryRunsAgainWithTheNextAttempt() = runTest {
        outcomes[refresh.type] = TaskOutcome.Retry("offline")
        scheduler.enqueue(OneTimeTask(refresh, NoPayload))
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Pending

        outcomes[refresh.type] = TaskOutcome.Success
        driver.setInitialDelayMet(workManager.workId(refresh.type.value))

        seen.map { it.second.attempt } shouldContainExactly listOf(1, 2)
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Succeeded
    }

    @Test
    fun aFailureIsFinal() = runTest {
        outcomes[refresh.type] = TaskOutcome.Failure("broken")
        scheduler.enqueue(OneTimeTask(refresh, NoPayload))

        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Failed
    }

    @Test
    fun cancelStopsThePendingTask_andRemovingTheUsersDataForgetsItLikeAFinishedOne() = runTest {
        scheduler.enqueue(OneTimeTask(item, ItemPayload("done"), uniqueKey = "done"))
        scheduler.enqueue(OneTimeTask(refresh, NoPayload, initialDelay = 1.hours))
        scheduler.cancel(refresh.type) shouldBe Result.Success(Unit)
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Cancelled

        FinishedWorkUserData(scheduler).clear() shouldBe Result.Success(Unit)

        scheduler.observe(refresh.type).first() shouldBe TaskStatus.NotScheduled
        scheduler.observe(item.type, "done").first() shouldBe TaskStatus.NotScheduled
    }

    @Test
    fun cancelAllLeavesOtherWorkAlone() = runTest {
        val foreign = OneTimeWorkRequestBuilder<TaskWorker>().setInitialDelay(1, TimeUnit.HOURS).build()
        workManager.enqueue(foreign).result.get()
        scheduler.enqueue(OneTimeTask(refresh, NoPayload, initialDelay = 1.hours))

        scheduler.cancelAll()

        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Cancelled
        workManager.getWorkInfoById(foreign.id).get()!!.state shouldBe WorkInfo.State.ENQUEUED
    }

    @Test
    fun aPeriodicTaskRunsEachPeriodAndStaysPending() = runTest {
        val task = PeriodicTask(refresh, every = 6.hours, constraints = TaskConstraints.None)
        scheduler.schedule(task) shouldBe Result.Success(Unit)
        val id = workManager.workId(refresh.type.value)
        seen.size shouldBe 1 // the first period has no delay

        driver.setPeriodDelayMet(id)
        driver.setPeriodDelayMet(id)

        seen.size shouldBe 3
        scheduler.observe(refresh.type).first() shouldBe TaskStatus.Pending
        scheduler.schedule(PeriodicTask(refresh, every = 30.minutes))
        workManager.workId(refresh.type.value) shouldBe id
    }

    @Test
    fun aTooLargePayloadIsRefusedBeforeWorkManager() = runTest {
        val large = ItemPayload("x".repeat(MAX_PAYLOAD_BYTES))

        scheduler.enqueue(OneTimeTask(item, large)).shouldBeInstanceOf<Result.Failure<ScheduleError>>().error shouldBe ScheduleError.PayloadTooLarge
        scheduler.observe(item.type).first() shouldBe TaskStatus.NotScheduled
    }

    private fun <P : Any> handler(definition: TaskDefinition<P>) = object : BackgroundTaskHandler<P> {
        override val definition = definition

        override suspend fun run(payload: P, context: TaskContext): TaskOutcome {
            seen += payload to context
            return outcomes[definition.type] ?: TaskOutcome.Success
        }
    }
}

private fun WorkManager.workId(uniqueName: String): UUID = getWorkInfosForUniqueWork(uniqueName).get().last().id