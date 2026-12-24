package com.yandey.kmplate.feature.publishers.domain.usecase

import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObservePublishersUseCase(private val repository: PublisherRepository) {
    operator fun invoke(): Flow<List<Publisher>> = repository.observePublishers()
}