package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.loadStateOf
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.CancelDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ClearTaskRunsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveDemoTaskStatusesUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTaskRunsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.RunDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toMessage
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toUiModel
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * Schedules the sample's tasks and shows what the platform and the handlers report. A refused task is a message: on iOS
 * that is expected (Background App Refresh off, or the simulator).
 */
@KoinViewModel
internal class BackgroundTasksHomeViewModel(
    observeStatuses: ObserveDemoTaskStatusesUseCase,
    observeRuns: ObserveTaskRunsUseCase,
    private val runTask: RunDemoTaskUseCase,
    private val cancelTask: CancelDemoTaskUseCase,
    private val clearRuns: ClearTaskRunsUseCase,
    private val messages: UserMessageController,
) : MviViewModel<BackgroundTasksHomeUiState, BackgroundTasksHomeUiEvent, BackgroundTasksHomeUiEffect>(BackgroundTasksHomeUiState()) {
    init {
        collectIntoState(observeStatuses()) { copy(statuses = it) }
        collectIntoState(observeRuns()) { runs -> copy(runs = loadStateOf(runs.map { it.toUiModel() }, isEmpty = { it.isEmpty() })) }
    }

    override fun onEvent(event: BackgroundTasksHomeUiEvent) = when (event) {
        BackgroundTasksHomeUiEvent.Back -> sendEffect(BackgroundTasksHomeUiEffect.NavigateBack)
        is BackgroundTasksHomeUiEvent.Run -> command { runTask(event.task) }
        is BackgroundTasksHomeUiEvent.RunUnique -> command { runTask(DemoTask.Unique, event.policy) }
        is BackgroundTasksHomeUiEvent.Cancel -> command { cancelTask(event.task) }
        BackgroundTasksHomeUiEvent.ClearRuns -> command { clearRuns() }
    }

    // Every tap is its own command (tapping Keep twice is the point), so no launchSingle here.
    private fun command(block: suspend () -> EmptyResult<BackgroundTasksError>) {
        viewModelScope.launch { block().onFailure { messages.post(UserMessage(it.toMessage())) } }
    }
}