package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.Factory

/** Every task's status in one map, in [DemoTask] order. */
@Factory
class ObserveDemoTaskStatusesUseCase(private val repository: BackgroundTasksRepository) {
    operator fun invoke(): Flow<Map<DemoTask, DemoTaskStatus>> =
        combine(DemoTask.entries.map { task -> repository.observeStatus(task) }) { statuses -> DemoTask.entries.zip(statuses).toMap() }
}