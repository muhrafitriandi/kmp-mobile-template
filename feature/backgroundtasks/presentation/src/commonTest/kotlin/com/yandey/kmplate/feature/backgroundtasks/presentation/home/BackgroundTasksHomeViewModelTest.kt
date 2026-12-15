package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.CancelDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ClearTaskRunsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveDemoTaskStatusesUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.ObserveTaskRunsUseCase
import com.yandey.kmplate.feature.backgroundtasks.domain.usecase.RunDemoTaskUseCase
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.Res
import com.yandey.kmplate.feature.backgroundtasks.presentation.generated.resources.backgroundtasks_error_not_permitted
import com.yandey.kmplate.feature.backgroundtasks.presentation.mapper.toUiModel
import com.yandey.kmplate.feature.backgroundtasks.testing.FakeBackgroundTasksRepository
import com.yandey.kmplate.feature.backgroundtasks.testing.aTaskRun
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.time.Instant

class BackgroundTasksHomeViewModelTest {
    private val repository = FakeBackgroundTasksRepository()
    private val messages = UserMessageController()

    private fun viewModel() = BackgroundTasksHomeViewModel(
        ObserveDemoTaskStatusesUseCase(repository),
        ObserveTaskRunsUseCase(repository),
        RunDemoTaskUseCase(repository),
        CancelDemoTaskUseCase(repository),
        ClearTaskRunsUseCase(repository),
        messages,
    )

    @Test
    fun statusesAndRunsAreShown_andAnEmptyLogIsEmpty() = runViewModelTest {
        val vm = viewModel()
        vm.state.value.runs shouldBe LoadState.Empty

        repository.setStatus(DemoTask.Flaky, DemoTaskStatus.Running)
        repository.runs.value = listOf(aTaskRun(id = 1, task = DemoTask.Flaky, attempt = 2, outcome = RunOutcome.Retried))

        vm.state.value.statuses.getValue(DemoTask.Flaky) shouldBe DemoTaskStatus.Running
        vm.state.value.runs.contentOrNull()!!.single().let {
            it.attempt shouldBe 2
            it.outcome shouldBe RunOutcome.Retried
        }
    }

    @Test
    fun everyTapIsACommand_evenTheSameOneTwice() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Keep))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Keep))
        vm.onEvent(BackgroundTasksHomeUiEvent.RunUnique(UniquePolicy.Replace))
        vm.onEvent(BackgroundTasksHomeUiEvent.Cancel(DemoTask.Long))
        vm.onEvent(BackgroundTasksHomeUiEvent.ClearRuns)

        repository.calls shouldContainExactly listOf(
            "run Once Keep",
            "run Unique Keep",
            "run Unique Keep",
            "run Unique Replace",
            "cancel Long",
            "clearRuns",
        )
    }

    @Test
    fun aRefusalIsAMessage() = runViewModelTest {
        val vm = viewModel()
        repository.nextResult = Result.Failure(BackgroundTasksError.NotScheduled(BackgroundTasksError.Refusal.NotPermitted))

        vm.onEvent(BackgroundTasksHomeUiEvent.Run(DemoTask.Once))

        messages.current.first()!!.text shouldBe UiText.Resource(Res.string.backgroundtasks_error_not_permitted)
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
    fun aRunsTimeIsInTheGivenZone() {
        val run = aTaskRun(finishedAt = Instant.parse("2026-01-01T09:05:07Z"))

        run.toUiModel(TimeZone.UTC).time shouldBe "09:05:07"
    }
}