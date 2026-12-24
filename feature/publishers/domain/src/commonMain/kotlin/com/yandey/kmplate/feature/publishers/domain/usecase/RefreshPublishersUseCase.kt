package com.yandey.kmplate.feature.publishers.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import org.koin.core.annotation.Factory

/** A pull-to-refresh always reloads; opening the screen ([onlyIfStale]) reloads only an old or empty cache. */
@Factory
class RefreshPublishersUseCase(private val repository: PublisherRepository) {
    suspend operator fun invoke(onlyIfStale: Boolean = false): EmptyResult<PublishersError> = if (onlyIfStale) repository.refreshIfStale() else repository.refresh()
}