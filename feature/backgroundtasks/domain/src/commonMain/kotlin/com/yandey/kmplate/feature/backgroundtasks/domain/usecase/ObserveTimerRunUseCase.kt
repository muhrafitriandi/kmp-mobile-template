package com.yandey.kmplate.feature.backgroundtasks.domain.usecase

import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveTimerRunUseCase(private val repository: BackgroundTasksRepository) {
    operator fun invoke(): Flow<TimerRun?> = repository.observeTimer()
}