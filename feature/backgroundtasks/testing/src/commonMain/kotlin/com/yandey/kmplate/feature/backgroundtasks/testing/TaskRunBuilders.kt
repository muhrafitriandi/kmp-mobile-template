package com.yandey.kmplate.feature.backgroundtasks.testing

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import kotlin.time.Instant

/** 2026-01-01T00:00:00Z, the same fixed start as TestClock. */
private const val FIXED_EPOCH_SECONDS = 1_767_225_600L

/** A run for tests: name only what the test is about. */
fun aTaskRun(
    id: Long = 1,
    task: DemoTask = DemoTask.Once,
    attempt: Int = 1,
    outcome: RunOutcome = RunOutcome.Succeeded,
    finishedAt: Instant = Instant.fromEpochSeconds(FIXED_EPOCH_SECONDS),
): TaskRun = TaskRun(id = id, task = task, attempt = attempt, outcome = outcome, finishedAt = finishedAt)