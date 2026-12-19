package com.yandey.kmplate.feature.backgroundtasks.presentation.model

import kotlinx.datetime.LocalTime

/** The timer's latest attempt, ready to show; times are in the device's time zone, formatted where they are drawn. */
internal data class TimerUiModel(
    val phase: TimerPhase,
    val attempt: Int,
    val elapsedSeconds: Int,
    val totalSeconds: Int,
    val startedAt: LocalTime,
    val lastBeatAt: LocalTime,
    /** Whole seconds the system paused the app while it counted, or null when the count kept up with the clock. */
    val pausedSeconds: Long?,
) {
    /** From 0 to 1. */
    val progress: Float get() = if (totalSeconds > 0) elapsedSeconds.toFloat() / totalSeconds else 0f
}

/** Where the timer is, from its saved row and the task's status. */
internal enum class TimerPhase {
    Counting,
    Finished,
    Cancelled,

    /** Not counting and never ended: the process stopped mid-count. */
    Stopped,
}