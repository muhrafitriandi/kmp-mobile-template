package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.CancelDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ClearTaskHistoryUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveDemoTaskStatusesUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTaskEventsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTimerRunUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.RunDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_open_settings
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.isFixedInSettings
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toMessage
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toTimeline
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toUiModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * Schedules the sample's tasks and shows, under each, what happened: what was asked, what the platform said, what each
 * attempt did. A refused task is a message: on iOS
 * that is expected (Background App Refresh off, or the simulator), and "Background App Refresh off" offers the settings.
 */
@KoinViewModel
internal class BackgroundTasksHomeViewModel(
    observeStatuses: ObserveDemoTaskStatusesUseCase,
    observeEvents: ObserveTaskEventsUseCase,
    observeTimer: ObserveTimerRunUseCase,
    private val runTask: RunDemoTaskUseCase,
    private val cancelTask: CancelDemoTaskUseCase,
    private val clearHistory: ClearTaskHistoryUseCase,
    private val messages: UserMessageController,
    private val externalActions: ExternalActions,
) : MviViewModel<BackgroundTasksHomeUiState, BackgroundTasksHomeUiEvent, BackgroundTasksHomeUiEffect>(BackgroundTasksHomeUiState()) {
    init {
        // One collector, so the timer's phase always reads the status it was mapped with.
        collectIntoState(combine(observeStatuses(), observeTimer()) { statuses, timer -> statuses to timer }) { (statuses, timer) ->
            copy(statuses = statuses, timer = timer?.toUiModel(statuses.getValue(DemoTask.Timer)))
        }
        collectIntoState(observeEvents()) { events -> copy(timelines = events.mapValues { (_, taskEvents) -> taskEvents.toTimeline() }) }
    }

    override fun onEvent(event: BackgroundTasksHomeUiEvent) = when (event) {
        BackgroundTasksHomeUiEvent.Back -> sendEffect(BackgroundTasksHomeUiEffect.NavigateBack)
        is BackgroundTasksHomeUiEvent.Run -> command { runTask(event.task) }
        is BackgroundTasksHomeUiEvent.RunUnique -> command { runTask(DemoTask.Unique, event.policy) }
        is BackgroundTasksHomeUiEvent.Cancel -> command { cancelTask(event.task) }
        BackgroundTasksHomeUiEvent.ClearHistory -> command { clearHistory() }
    }

    // Every tap is its own command (tapping Keep twice is the point), so no launchSingle here.
    private fun command(block: suspend () -> EmptyResult<BackgroundTasksError>) {
        viewModelScope.launch { block().onFailure { report(it) } }
    }

    /** A refusal the user can fix in the system settings (iOS: Background App Refresh) offers to open them. */
    private suspend fun report(error: BackgroundTasksError) {
        if (!error.isFixedInSettings()) return messages.post(UserMessage(error.toMessage()))
        val result = messages.show(UserMessage(error.toMessage(), actionLabel = UiText.Resource(Res.string.backgroundtasks_open_settings)))
        // Opening the settings can only fail on a device without a settings app: nothing more to tell the user then.
        if (result == MessageResult.ActionPerformed) externalActions.openAppSettings()
    }
}