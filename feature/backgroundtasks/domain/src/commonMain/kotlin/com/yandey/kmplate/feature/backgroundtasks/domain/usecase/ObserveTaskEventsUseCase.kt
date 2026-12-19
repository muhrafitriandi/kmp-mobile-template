package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.Factory

/** Every task's newest events, newest first, in one map in [DemoTask] order. */
@Factory
class ObserveTaskEventsUseCase(private val repository: BackgroundTasksRepository) {
    operator fun invoke(): Flow<Map<DemoTask, List<TaskEvent>>> =
        combine(DemoTask.entries.map { task -> repository.observeEvents(task) }) { events -> DemoTask.entries.zip(events).toMap() }
}