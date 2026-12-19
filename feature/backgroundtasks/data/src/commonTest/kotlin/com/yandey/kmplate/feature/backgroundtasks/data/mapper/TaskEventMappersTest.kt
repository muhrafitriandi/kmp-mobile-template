package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.Refusal
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TaskEventMappersTest {
    private val at = Instant.fromEpochMilliseconds(1_000)

    /** One of each kind, and each variant a column tells apart. */
    private val everyKind = listOf(
        TaskEventKind.Scheduled(20.seconds),
        TaskEventKind.Scheduled(30.seconds, needsNetwork = true),
        TaskEventKind.KeptExisting,
        TaskEventKind.Replaced(20.seconds),
        TaskEventKind.Refused(Refusal.NotPermitted),
        TaskEventKind.CancelRequested,
        TaskEventKind.Started(1),
        TaskEventKind.Succeeded(1),
        TaskEventKind.Retrying(2, nextIn = 20.seconds),
        TaskEventKind.Failed(1),
        TaskEventKind.Failed(3, gaveUp = true),
        TaskEventKind.Cancelled(2),
        TaskEventKind.Pruned(1, count = 4),
    )

    @Test
    fun everyKindReadsBackAsItWasWritten() {
        everyKind.map { it.toEntity(DemoTask.Flaky, at).toDomain()?.kind } shouldContainExactly everyKind
    }

    @Test
    fun aRowKeepsItsIdTaskAndTime() {
        TaskEventKind.Started(1).toEntity(DemoTask.Timer, at).copy(id = 9).toDomain() shouldBe
            TaskEvent(id = 9, task = DemoTask.Timer, at = at, kind = TaskEventKind.Started(1))
    }

    @Test
    fun theStoredValuesAreStable() {
        TaskEventKind.Scheduled(30.seconds, needsNetwork = true).toEntity(DemoTask.WhenOnline, at) shouldBe
            TaskEventEntity(task = "WhenOnline", kind = "scheduled", amount = 30, detail = "network", atMillis = 1_000)
        TaskEventKind.Refused(Refusal.TooManyPending).toEntity(DemoTask.Once, at).detail shouldBe "toomanypending"
        TaskEventKind.Failed(3, gaveUp = true).toEntity(DemoTask.Flaky, at).kind shouldBe "gave_up"
    }

    @Test
    fun aRowThisReleaseCantRead_isLeftOut() {
        val row = TaskEventEntity(task = "Once", kind = "started", attempt = 1, atMillis = 0)

        listOf(
            row.copy(task = "Gone"),
            row.copy(kind = "exploded"),
            row.copy(attempt = null),
            row.copy(kind = "retrying", amount = null),
            row.copy(kind = "scheduled", amount = null),
            row.copy(kind = "refused", detail = "asteroid"),
        ).map { it.toDomain() } shouldBe List(6) { null }
    }
}