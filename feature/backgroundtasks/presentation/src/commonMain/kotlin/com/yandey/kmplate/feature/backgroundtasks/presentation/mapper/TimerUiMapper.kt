package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel
import kotlinx.datetime.TimeZone

/** A pause shorter than this is the second's own write and scheduling, not the system: not shown. */
internal const val PAUSE_SHOWN_FROM_SECONDS = 2L

/**
 * [status] is the timer task's own: a row that never ended is counting while the task runs, cancelled when it was
 * cancelled (its row may lag behind by a write), and otherwise stopped mid-count.
 */
internal fun TimerRun.toUiModel(status: DemoTaskStatus, timeZone: TimeZone = TimeZone.currentSystemDefault()): TimerUiModel = TimerUiModel(
    phase = phase(status),
    attempt = attempt,
    elapsedSeconds = elapsedSeconds,
    totalSeconds = totalSeconds,
    startedAt = startedAt.toClockTime(timeZone),
    lastBeatAt = lastBeatAt.toClockTime(timeZone),
    pausedSeconds = pausedFor.inWholeSeconds.takeIf { it >= PAUSE_SHOWN_FROM_SECONDS },
)

private fun TimerRun.phase(status: DemoTaskStatus): TimerPhase = when (end) {
    TimerEnd.Finished -> TimerPhase.Finished

    TimerEnd.Cancelled -> TimerPhase.Cancelled

    null -> when (status) {
        DemoTaskStatus.Running -> TimerPhase.Counting
        DemoTaskStatus.Cancelled -> TimerPhase.Cancelled
        else -> TimerPhase.Stopped
    }
}