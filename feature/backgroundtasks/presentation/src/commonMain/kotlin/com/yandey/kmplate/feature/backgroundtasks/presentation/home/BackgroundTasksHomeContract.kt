package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TaskRunUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerUiModel

/** Every task with its status, the timer's latest attempt (null before the first), and the run log (the main content, ADR 0011). */
internal data class BackgroundTasksHomeUiState(
    val statuses: Map<DemoTask, DemoTaskStatus> = DemoTask.entries.associateWith { DemoTaskStatus.Idle },
    val timer: TimerUiModel? = null,
    val runs: LoadState<List<TaskRunUiModel>> = LoadState.Loading,
)

internal sealed interface BackgroundTasksHomeUiEvent {
    data object Back : BackgroundTasksHomeUiEvent

    data class Run(val task: DemoTask) : BackgroundTasksHomeUiEvent

    data class RunUnique(val policy: UniquePolicy) : BackgroundTasksHomeUiEvent

    data class Cancel(val task: DemoTask) : BackgroundTasksHomeUiEvent

    data object ClearRuns : BackgroundTasksHomeUiEvent
}

internal sealed interface BackgroundTasksHomeUiEffect {
    data object NavigateBack : BackgroundTasksHomeUiEffect
}