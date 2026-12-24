package com.yandey.kmplate.feature.publishers.data.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.core.annotation.Single

/**
 * Keeps the publishers in memory, so the feature runs end to end from the first build. Replace the list with Room as the
 * single source of truth and [refresh] with a remote data source (safeApiCall), as kmp-data-layer describes.
 */
@Single
internal class PublisherRepositoryImpl : PublisherRepository {
    private val publishers = MutableStateFlow<List<Publisher>>(emptyList())

    override fun observePublishers(): Flow<List<Publisher>> = publishers

    override suspend fun refresh(): EmptyResult<PublishersError> = Result.Success(Unit)
}