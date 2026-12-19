package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import org.koin.core.annotation.Factory

/** Schedules a task. For [DemoTask.Cleanup] it is one run now; the periodic one stays as declared. */
@Factory
class RunDemoTaskUseCase(private val repository: BackgroundTasksRepository) {
    suspend operator fun invoke(task: DemoTask, policy: UniquePolicy = UniquePolicy.Keep): EmptyResult<BackgroundTasksError> = repository.run(task, policy)
}