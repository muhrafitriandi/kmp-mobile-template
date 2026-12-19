package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.testing.FakeBackgroundTasksRepository
import com.yandey.kmplate.feature.backgroundtasks.testing.aTaskEvent
import com.yandey.kmplate.feature.backgroundtasks.testing.aTimerRun
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class BackgroundTasksUseCasesTest {
    private val repository = FakeBackgroundTasksRepository()

    @Test
    fun statusesCoverEveryTaskInOrder() = runTest {
        repository.setStatus(DemoTask.Flaky, DemoTaskStatus.Pending)

        val statuses = ObserveDemoTaskStatusesUseCase(repository)().first()

        statuses.keys.toList() shouldContainExactly DemoTask.entries
        statuses.getValue(DemoTask.Flaky) shouldBe DemoTaskStatus.Pending
        statuses.getValue(DemoTask.Once) shouldBe DemoTaskStatus.Idle
    }

    @Test
    fun eventsCoverEveryTaskInOrder_eachWithItsOwn() = runTest {
        repository.events.value = mapOf(DemoTask.Broken to listOf(aTaskEvent(id = 2, task = DemoTask.Broken), aTaskEvent(id = 1, task = DemoTask.Broken)))

        val events = ObserveTaskEventsUseCase(repository)().first()

        events.keys.toList() shouldContainExactly DemoTask.entries
        events.getValue(DemoTask.Broken).map { it.id } shouldContainExactly listOf(2L, 1L)
        events.getValue(DemoTask.Once) shouldBe emptyList()
    }

    @Test
    fun theTimerIsTheRepositorysTimer() = runTest {
        ObserveTimerRunUseCase(repository)().first() shouldBe null

        repository.timer.value = aTimerRun(elapsedSeconds = 12)

        ObserveTimerRunUseCase(repository)().first()?.elapsedSeconds shouldBe 12
    }

    @Test
    fun commandsReachTheRepository() = runTest {
        RunDemoTaskUseCase(repository)(DemoTask.Once)
        RunDemoTaskUseCase(repository)(DemoTask.Unique, UniquePolicy.Replace)
        CancelDemoTaskUseCase(repository)(DemoTask.Timer)
        ClearTaskHistoryUseCase(repository)()

        repository.calls shouldContainExactly listOf("run Once Keep", "run Unique Replace", "cancel Timer", "clearHistory")
    }
}