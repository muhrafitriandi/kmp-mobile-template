package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TaskDefinitionTest {
    @Test
    fun taskType_acceptsLowercaseDottedAndDashedNames() {
        listOf("articles.refresh", "a", "sync-2.upload-photos", "x".repeat(64)).forEach { TaskType(it).value shouldBe it }
    }

    @Test
    fun taskType_rejectsWhatCantBePersistedSafely() {
        listOf("", "Articles", "articles..refresh", ".refresh", "refresh.", "a b", "ärticles", "a/b", "a_b", "😀", "x".repeat(65))
            .forEach { shouldThrow<IllegalArgumentException> { TaskType(it) } }
    }

    @Test
    fun theTimeout_defaultsToTheBudget_andMayNotExceedIt() {
        TaskDefinition(TaskType("a"), serializer<NoPayload>()).timeout shouldBe TaskBudget.Short.defaultTimeout
        TaskDefinition(TaskType("a"), serializer<NoPayload>(), budget = TaskBudget.Long).timeout shouldBe TaskBudget.Long.defaultTimeout

        shouldThrow<IllegalArgumentException> { TaskDefinition(TaskType("a"), serializer<NoPayload>(), timeout = 1.minutes) }
        shouldThrow<IllegalArgumentException> { TaskDefinition(TaskType("a"), serializer<NoPayload>(), timeout = 0.seconds) }
    }

    @Test
    fun linearBackoff_growsByTheInitialDelay() {
        val policy = RetryPolicy(backoff = Backoff.Linear, initialDelay = 30.seconds)

        (2..4).map(policy::delayBefore) shouldBe listOf(30.seconds, 60.seconds, 90.seconds)
    }

    @Test
    fun exponentialBackoff_doubles_andStopsAtFiveHours_evenForAbsurdAttempts() {
        val policy = RetryPolicy(backoff = Backoff.Exponential, initialDelay = 10.seconds)

        (2..5).map(policy::delayBefore) shouldBe listOf(10.seconds, 20.seconds, 40.seconds, 80.seconds)
        policy.delayBefore(20) shouldBe 5.hours
        policy.delayBefore(Int.MAX_VALUE) shouldBe 5.hours
    }

    @Test
    fun retryPolicy_rejectsWhatThePlatformsCantDo() {
        shouldThrow<IllegalArgumentException> { RetryPolicy(maxAttempts = 0) }
        shouldThrow<IllegalArgumentException> { RetryPolicy(maxAttempts = 21) }
        shouldThrow<IllegalArgumentException> { RetryPolicy(initialDelay = 9.seconds) }
        shouldThrow<IllegalArgumentException> { RetryPolicy().delayBefore(1) }
    }

    @Test
    fun aPeriodicTask_needsAtLeastFifteenMinutes() {
        PeriodicTask(succeeding, every = 15.minutes).every shouldBe 15.minutes
        shouldThrow<IllegalArgumentException> { PeriodicTask(succeeding, every = 14.minutes) }
    }

    @Test
    fun aOneTimeTask_rejectsANegativeDelayAndABlankKey() {
        shouldThrow<IllegalArgumentException> { OneTimeTask(succeeding, NoPayload, initialDelay = (-1).seconds) }
        shouldThrow<IllegalArgumentException> { OneTimeTask(succeeding, NoPayload, uniqueKey = " ") }
    }

    @Test
    fun aPayload_encodesUpToTheLimit_andIsTooLargeBeyondIt() {
        val overhead = """{"id":"","note":""}""".length
        val fits = ItemPayload(id = "", note = "x".repeat(MAX_PAYLOAD_BYTES - overhead))

        (item.encode(fits) is Result.Success) shouldBe true
        item.encode(fits.copy(note = fits.note + "x")) shouldBe Result.Failure(ScheduleError.PayloadTooLarge)
    }

    @Test
    fun thePayloadLimit_countsUtf8Bytes_notCharacters() {
        val emoji = ItemPayload(id = "", note = "😀".repeat(MAX_PAYLOAD_BYTES / 4))

        item.encode(emoji) shouldBe Result.Failure(ScheduleError.PayloadTooLarge)
    }

    @Test
    fun storedPayloads_keepTheirJson_soOlderReleasesStillDecode() {
        // Golden strings: a change here means stored tasks from the last release no longer decode.
        item.encode(ItemPayload(id = "42")) shouldBe Result.Success("""{"id":"42","note":""}""")
        succeeding.encode(NoPayload) shouldBe Result.Success("{}")
    }
}