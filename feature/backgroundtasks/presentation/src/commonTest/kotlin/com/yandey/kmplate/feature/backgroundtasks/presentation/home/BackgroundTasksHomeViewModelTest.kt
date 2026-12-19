package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.CancelDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ClearTaskHistoryUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveDemoTaskStatusesUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTaskEventsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTimerRunUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.RunDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_not_permitted
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_too_many
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_open_settings
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.backgroundtasks.presentation.model.TimerPhase
import com.yandey.kmplate.feature.backgroundtasks.testing.FakeBackgroundTasksRepository
import com.yandey.kmplate.feature.backgroundtasks.testing.aTaskEvent
import com.yandey.kmplate.feature.backgroundtasks.testing.aTimerRun
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class BackgroundTasksHomeViewModelTest {
    private val repository = FakeBackgroundTasksRepository()
    private val messages = UserMessageController()
    private val externalActions = FakeExternalActions()

    private fun viewModel() = BackgroundTasksHomeViewModel(
        ObserveDemoTaskStatusesUseCase(repository),
        ObserveTaskEventsUseCase(repository),
        ObserveTimerRunUseCase(repository),
        RunDemoTaskUseCase(repository),
        CancelDemoTaskUseCase(repository),
        ClearTaskHistoryUseCase(repository),
        messages,
        externalActions,
    )

    @Test
    fun statusesAndTimelinesAreShown_eachTimelineOldestFirst() = runViewModelTest {
        val vm = viewModel()
        vm.state.value.timelines.values.flatten() shouldBe emptyList()

        repository.setStatus(DemoTask.Flaky, DemoTaskStatus.Running)
        repository.events.value = mapOf(
            DemoTask.Flaky to listOf(
                aTaskEvent(id = 2, task = DemoTask.Flaky, kind = TaskEventKind.Started(1)),
                aTaskEvent(id = 1, task = DemoTask.Flaky, kind = TaskEventKind.Scheduled(0.seconds)),
            ),
        )

        vm.state.value.statuses.getValue(DemoTask.Flaky) shouldBe DemoTaskStatus.Running
        vm.state.value.timelines.getValue(DemoTask.Flaky).map { it.id } shouldContainExactly listOf(1L, 2L)
        vm.state.value.timelines.getValue(DemoTask.Once) shouldBe emptyList()
    }

    @Test
    fun theTimerIsShownWithItsTasksStatus_asItCounts() = runViewModelTest {
        val vm = viewModel()
        vm.state.value.timer shouldBe null

        repository.setStatus(DemoTask.Timer, DemoTaskStatus.Running)
        repository.timer.value = aTimerRun(attempt = 2, elapsedSeconds = 23)

        vm.state.value.timer!!.let {
            it.phase shouldBe TimerPhase.Counting
            it.attempt shouldBe 2
            it.elapsedSeconds shouldBe 23
        }

        repository.setStatus(DemoTask.Timer, DemoTaskStatus.Pending)

        vm.state.value.timer!!.phase shouldBe TimerPhase.Stopped
    }

    @Test
    fun everyTapIsACommand_evenTheSameOneTwice() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Keep))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Keep))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Replace))
        vm.onEvent(BackgroundTasksHomeUiEvent.Cancel(DemoTask.Timer))
        vm.onEvent(BackgroundTasksHomeUiEvent.ClearHistory)

        repository.calls shouldContainExactly listOf(
            "run Once Keep",
            "run Unique Keep",
            "run Unique Keep",
            "run Unique Replace",
            "cancel Timer",
            "clearHistory",
        )
    }

    @Test
    fun aRefusalIsAMessage() = runViewModelTest {
        val vm = viewModel()
        repository.nextResult = Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.TooManyPending))

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))

        messages.current.first()!!.let {
            it.text shouldBe UiText.Resource(Res.string.backgroundtasks_error_too_many)
            it.actionLabel shouldBe null
        }
    }

    @Test
    fun notPermitted_offersTheSettings_andTheActionOpensThem() = runViewModelTest {
        val vm = viewModel()
        repository.nextResult = Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.NotPermitted))

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))
        val message = messages.current.first()!!
        message.text shouldBe UiText.Resource(Res.string.backgroundtasks_error_not_permitted)
        message.actionLabel shouldBe UiText.Resource(Res.string.backgroundtasks_open_settings)
        externalActions.calls shouldBe emptyList()

        messages.onResult(message, MessageResult.ActionPerformed)

        externalActions.calls shouldBe listOf("openAppSettings")
    }

    @Test
    fun notPermitted_dismissed_opensNothing() = runViewModelTest {
        val vm = viewModel()
        repository.nextResult = Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.NotPermitted))

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))
        messages.onResult(messages.current.first()!!, MessageResult.Dismissed)

        externalActions.calls shouldBe emptyList()
    }

    @Test
    fun backNavigatesBack() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(BackgroundTasksHomeUiEvent.Back)
            effects.awaitItem() shouldBe BackgroundTasksHomeUiEffect.NavigateBack
        }
    }

    @Test
    fun anEventsTimeIsInTheGivenZone() {
        val event = aTaskEvent(at = Instant.parse("2026-01-01T09:05:07Z"))

        event.toUiModel(TimeZone.UTC).time shouldBe LocalTime(9, 5, 7)
    }
}