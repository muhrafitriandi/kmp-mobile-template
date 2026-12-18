package com.yandey.kmplate.feature.backgroundtasks.presentation.model

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome

/** One row of the run log; [time] is already formatted in the device's time zone. */
internal data class TaskRunUiModel(
    val id: Long,
    val task: DemoTask,
    val attempt: Int,
    val outcome: RunOutcome,
    val time: String,
)