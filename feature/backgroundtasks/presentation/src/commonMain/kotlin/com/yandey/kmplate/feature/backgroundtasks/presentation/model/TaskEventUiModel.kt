package com.yandey.kmplate.feature.backgroundtasks.presentation.model

import com.yandey.kmplate.core.presentation.text.UiText

/** One line of a task's timeline; [time] is already formatted in the device's time zone. */
internal data class TaskEventUiModel(
    val id: Long,
    val time: String,
    val text: UiText,
)