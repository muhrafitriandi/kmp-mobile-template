package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import org.koin.core.annotation.Factory

@Factory
class ClearTaskRunsUseCase(private val repository: BackgroundTasksRepository) {
    suspend operator fun invoke(): EmptyResult<BackgroundTasksError> = repository.clearRuns()
}