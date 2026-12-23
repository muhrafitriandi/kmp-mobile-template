package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import co.touchlab.kermit.StaticConfig
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class BackgroundWorkTest {
    private val scheduled = mutableListOf<TaskType>()
    private var result: EmptyResult<ScheduleError> = Result.Success(Unit)
    private val scheduler = object : PeriodicScheduler {
        override suspend fun schedule(task: PeriodicTask): EmptyResult<ScheduleError> {
            scheduled += task.definition.type
            return result
        }
    }
    private val crashReporter = FakeCrashReporter()
    private val orphan = TaskDefinition(TaskType("test.orphan"), serializer<NoPayload>())

    @Test
    fun everyDeclaredPeriodicTaskIsScheduled() = runTest {
        scheduleDeclared(listOf(PeriodicTask(succeeding, 6.hours), PeriodicTask(retrying, 1.hours)), testRunner(), scheduler, logger, crashReporter)

        scheduled shouldContainExactly listOf(succeeding.type, retrying.type)
        crashReporter.exceptions shouldBe emptyList()
    }

    @Test
    fun aPeriodicTaskWithoutAHandlerIsReportedAndSkipped() = runTest {
        scheduleDeclared(listOf(PeriodicTask(orphan, 6.hours), PeriodicTask(succeeding, 6.hours)), testRunner(), scheduler, logger, crashReporter)

        scheduled shouldContainExactly listOf(succeeding.type)
        crashReporter.exceptions.single().message shouldBe "Periodic task test.orphan has no handler"
    }

    @Test
    fun aRefusedScheduleDoesNotStopTheOthers() = runTest {
        result = Result.Failure(ScheduleError.NotPermitted)

        scheduleDeclared(listOf(PeriodicTask(succeeding, 6.hours), PeriodicTask(retrying, 6.hours)), testRunner(), scheduler, logger, crashReporter)

        scheduled shouldContainExactly listOf(succeeding.type, retrying.type)
    }

    private val logger = Logger(StaticConfig())
}