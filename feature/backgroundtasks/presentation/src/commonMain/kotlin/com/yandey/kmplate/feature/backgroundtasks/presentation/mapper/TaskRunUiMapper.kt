package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskRunUiModel
import kotlinx.datetime.TimeZone

internal fun TaskRun.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()): TaskRunUiModel = TaskRunUiModel(
    id = id,
    task = task,
    attempt = attempt,
    outcome = outcome,
    time = finishedAt.toClockTime(timeZone),
)