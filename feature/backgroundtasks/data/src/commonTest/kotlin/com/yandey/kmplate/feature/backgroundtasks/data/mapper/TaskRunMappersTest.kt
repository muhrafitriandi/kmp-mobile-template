package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.NotScheduled
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.Refusal
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Instant

class TaskRunMappersTest {
    @Test
    fun aRowBecomesARun_andAnUnknownOneIsLeftOut() {
        TaskRunLogEntity(id = 3, task = "Flaky", attempt = 2, outcome = "retried", finishedAtMillis = 1_000).toDomain() shouldBe
            TaskRun(3, DemoTask.Flaky, 2, RunOutcome.Retried, Instant.fromEpochMilliseconds(1_000))
        TaskRunLogEntity(task = "Gone", attempt = 1, outcome = "succeeded", finishedAtMillis = 0).toDomain() shouldBe null
        TaskRunLogEntity(task = "Once", attempt = 1, outcome = "exploded", finishedAtMillis = 0).toDomain() shouldBe null
    }

    @Test
    fun aTimerRowBecomesARun_andAnUnknownEndReadsAsStoppedMidCount() {
        val row = TimerRunEntity(
            runId = "run-1",
            attempt = 2,
            totalSeconds = 60,
            elapsedSeconds = 12,
            startedAtMillis = 1_000,
            lastBeatAtMillis = 13_000,
            ended = "cancelled",
        )

        row.toDomain() shouldBe TimerRun(2, 60, 12, Instant.fromEpochMilliseconds(1_000), Instant.fromEpochMilliseconds(13_000), TimerEnd.Cancelled)
        row.copy(ended = "finished").toDomain().end shouldBe TimerEnd.Finished
        row.copy(ended = "exploded").toDomain().end shouldBe null
        row.copy(ended = null).toDomain().end shouldBe null
    }

    @Test
    fun everyStatusAndRefusalMaps() {
        TaskStatus.entries.map { it.toDemoStatus() } shouldBe DemoTaskStatus.entries
        ScheduleError.NotPermitted.toBackgroundTasksError() shouldBe NotScheduled(Refusal.NotPermitted)
        ScheduleError.Unavailable.toBackgroundTasksError() shouldBe NotScheduled(Refusal.Unavailable)
        ScheduleError.TooManyPending.toBackgroundTasksError() shouldBe NotScheduled(Refusal.TooManyPending)
        ScheduleError.PayloadTooLarge.toBackgroundTasksError() shouldBe NotScheduled(Refusal.Other)
    }
}