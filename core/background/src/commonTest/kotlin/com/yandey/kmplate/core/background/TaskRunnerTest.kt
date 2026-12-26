package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

class TaskRunnerTest {
    private val crashReporter = FakeCrashReporter()
    private val calls = Calls()
    private val runner = testRunner(testHandlers(calls), crashReporter)

    private suspend fun TaskRunner.run(
        definition: TaskDefinition<*>,
        attempt: Int = 1,
        payload: String = "{}",
    ) = run(definition.type, payload, TaskContext(attempt, runId = "run-$attempt"))

    @Test
    fun aHandlersOutcome_isReturned_withTheContextItWasGiven() = runTest {
        runner.run(succeeding, attempt = 2) shouldBe TaskOutcome.Success
        runner.run(failing) shouldBe TaskOutcome.Failure("broken")

        calls.seen.first().second shouldBe TaskContext(attempt = 2, runId = "run-2")
    }

    @Test
    fun aRetry_staysARetry_untilTheLastAttempt_thenIsAFailure() = runTest {
        runner.run(retrying, attempt = 1) shouldBe TaskOutcome.Retry("flaky")
        runner.run(retrying, attempt = 2) shouldBe TaskOutcome.Retry("flaky")

        val last = runner.run(retrying, attempt = 3)

        last.shouldBeInstanceOf<TaskOutcome.Failure>().reason shouldContain "gave up after 3 attempts"
    }

    @Test
    fun aRetryPastMaxAttempts_isAFailure_tooAfterAProcessDeathMiscount() = runTest {
        runner.run(retrying, attempt = 7).shouldBeInstanceOf<TaskOutcome.Failure>()
    }

    @Test
    fun aTask_startsAfterThePreloads_soItRunsInTheUsersLanguage() = runTest {
        var startedBefore = false
        val language = Preload("language") {
            delay(1.seconds)
            startedBefore = calls.seen.isNotEmpty()
        }

        testRunner(testHandlers(calls), crashReporter, listOf(language)).run(succeeding) shouldBe TaskOutcome.Success

        startedBefore shouldBe false
        calls.seen shouldHaveSize 1
    }

    @Test
    fun theTimeout_endsAHangingRun_asARetry() = runTest {
        runner.run(slow).shouldBeInstanceOf<TaskOutcome.Retry>().reason shouldContain "timed out"
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun cancellation_reachesTheHandler_andIsRethrown_notTurnedIntoAnOutcome() = runTest {
        val run = async(start = CoroutineStart.UNDISPATCHED) { runner.run(slow) }
        runCurrent()

        run.cancel()

        shouldThrow<CancellationException> { run.await() }
        crashReporter.exceptions.shouldBeEmpty()
    }

    @Test
    fun anException_isReported_andIsAFailure_neverARetry() = runTest {
        runner.run(throwing).shouldBeInstanceOf<TaskOutcome.Failure>().reason shouldContain "IllegalStateException"

        crashReporter.exceptions shouldHaveSize 1
    }

    @Test
    fun aPayload_isDecoded_ignoringUnknownKeys_andFillingDefaults() = runTest {
        runner.run(item, payload = """{"id":"42","added-in-a-later-release":true}""") shouldBe TaskOutcome.Success

        calls.seen.single().first shouldBe ItemPayload(id = "42", note = "")
    }

    @Test
    fun anUndecodablePayload_isAFailure_reported_andTheHandlerNeverRuns() = runTest {
        runner.run(item, payload = """{"note":"no id"}""") shouldBe TaskOutcome.Failure("undecodable payload")
        runner.run(item, payload = "not json") shouldBe TaskOutcome.Failure("undecodable payload")

        calls.seen.shouldBeEmpty()
        crashReporter.exceptions shouldHaveSize 2
    }

    @Test
    fun aTypeWithNoHandler_isAFailure_notACrash() = runTest {
        runner.run(TaskType("removed.in.this.release"), "{}", TaskContext(1, "r")) shouldBe TaskOutcome.Failure("no handler for removed.in.this.release")
    }

    @Test
    fun twoHandlersForOneType_failWhenTheRunnerIsBuilt() {
        val error = shouldThrow<IllegalArgumentException> {
            testRunner(listOf(handler(succeeding) { TaskOutcome.Success }, handler(succeeding) { TaskOutcome.Failure("other") }))
        }

        error.message.orEmpty() shouldContain "test.succeeding has 2 handlers"
    }

    @Test
    fun definitions_listEveryTypeWithAHandler() {
        runner.definitions.map { it.type } shouldBe listOf(succeeding, retrying, failing, slow, throwing, item).map { it.type }
    }
}