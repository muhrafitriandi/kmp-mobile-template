package com.yandey.kmplate.feature.backgroundtasks.presentation.model

import com.yandey.kmplate.core.presentation.text.UiText
import kotlinx.datetime.LocalTime

/** One line of a task's timeline; [time] is in the device's time zone, formatted where it is drawn (12 or 24 hours). */
internal data class TaskEventUiModel(
    val id: Long,
    val time: LocalTime,
    val text: UiText,
)