package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskEventUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel

/**
 * Every task with its status and its timeline (oldest first; a task without events has none), and the timer's latest
 * attempt (null before the first). All of it is local and always there, so no LoadState (ADR 0011): an empty timeline is
 * a task never run.
 */
internal data class BackgroundTasksHomeUiState(
    val statuses: Map<DemoTask, DemoTaskStatus> = DemoTask.entries.associateWith { DemoTaskStatus.Idle },
    val timelines: Map<DemoTask, List<TaskEventUiModel>> = emptyMap(),
    val timer: TimerUiModel? = null,
)

internal sealed interface BackgroundTasksHomeUiEvent {
    data object Back : BackgroundTasksHomeUiEvent

    data class Run(val task: DemoTask) : BackgroundTasksHomeUiEvent

    data class RunUnique(val policy: UniquePolicy) : BackgroundTasksHomeUiEvent

    data class Cancel(val task: DemoTask) : BackgroundTasksHomeUiEvent

    data object ClearHistory : BackgroundTasksHomeUiEvent
}

internal sealed interface BackgroundTasksHomeUiEffect {
    data object NavigateBack : BackgroundTasksHomeUiEffect
}