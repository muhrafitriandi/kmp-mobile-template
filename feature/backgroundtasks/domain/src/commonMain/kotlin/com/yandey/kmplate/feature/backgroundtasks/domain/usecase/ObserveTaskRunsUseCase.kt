package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveTaskRunsUseCase(private val repository: BackgroundTasksRepository) {
    operator fun invoke(): Flow<List<TaskRun>> = repository.observeRuns()
}