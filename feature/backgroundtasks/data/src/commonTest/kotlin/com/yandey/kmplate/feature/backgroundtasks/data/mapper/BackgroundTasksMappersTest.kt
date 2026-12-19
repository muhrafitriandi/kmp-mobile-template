package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.NotScheduled
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.Refusal
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Instant

class BackgroundTasksMappersTest {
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