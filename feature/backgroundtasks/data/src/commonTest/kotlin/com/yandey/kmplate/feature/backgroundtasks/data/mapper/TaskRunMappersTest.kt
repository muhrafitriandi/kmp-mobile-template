package com.yandey.kmplate.feature.backgroundtasks.data.mapper

import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskStatus
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.NotScheduled
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError.Refusal
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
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
    fun everyStatusAndRefusalMaps() {
        TaskStatus.entries.map { it.toDemoStatus() } shouldBe DemoTaskStatus.entries
        ScheduleError.NotPermitted.toBackgroundTasksError() shouldBe NotScheduled(Refusal.NotPermitted)
        ScheduleError.Unavailable.toBackgroundTasksError() shouldBe NotScheduled(Refusal.Unavailable)
        ScheduleError.TooManyPending.toBackgroundTasksError() shouldBe NotScheduled(Refusal.TooManyPending)
        ScheduleError.PayloadTooLarge.toBackgroundTasksError() shouldBe NotScheduled(Refusal.Other)
    }
}