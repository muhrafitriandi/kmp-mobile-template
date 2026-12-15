package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskRunUiModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** The time as `HH:mm:ss` in [timeZone]: a log, where seconds matter (retries are 10 s apart). */
internal fun TaskRun.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()): TaskRunUiModel {
    val time = finishedAt.toLocalDateTime(timeZone).time
    return TaskRunUiModel(
        id = id,
        task = task,
        attempt = attempt,
        outcome = outcome,
        time = listOf(time.hour, time.minute, time.second).joinToString(":") { it.toString().padStart(2, '0') },
    )
}