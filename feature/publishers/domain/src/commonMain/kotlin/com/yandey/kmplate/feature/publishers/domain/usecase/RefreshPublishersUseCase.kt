package com.yandey.kmplate.feature.publishers.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import org.koin.core.annotation.Factory

@Factory
class RefreshPublishersUseCase(private val repository: PublisherRepository) {
    suspend operator fun invoke(): EmptyResult<PublishersError> = repository.refresh()
}