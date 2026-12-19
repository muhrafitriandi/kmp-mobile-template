package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import org.koin.core.annotation.Factory

@Factory
class CancelDemoTaskUseCase(private val repository: BackgroundTasksRepository) {
    suspend operator fun invoke(task: DemoTask): EmptyResult<BackgroundTasksError> = repository.cancel(task)
}