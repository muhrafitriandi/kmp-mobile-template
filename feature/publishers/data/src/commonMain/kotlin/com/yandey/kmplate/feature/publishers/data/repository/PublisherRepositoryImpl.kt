package com.yandey.kmplate.feature.publishers.data.repository

import com.yandey.kmplate.core.common.cache.OfflineFirstItem
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.publishers.data.local.PublisherLocalDataSource
import com.yandey.kmplate.feature.publishers.data.mapper.toDomain
import com.yandey.kmplate.feature.publishers.data.remote.PublisherRemoteDataSource
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * Offline-first without paging: the server sends the whole list at once, so the list is one [OfflineFirstItem]. Room is
 * what the UI observes, and a refresh only fills it.
 */
@Single // owns the single-flight: one instance
internal class PublisherRepositoryImpl(
    remote: PublisherRemoteDataSource,
    private val local: PublisherLocalDataSource,
    clock: Clock,
) : PublisherRepository {
    private val publishers = OfflineFirstItem<Unit, List<Publisher>>(
        remote = { remote.fetchPublishers().map { it.toDomain() } },
        local = local,
        cacheTtl = CACHE_TTL,
        clock = clock,
    )

    override fun observePublishers(): Flow<List<Publisher>> = local.observePublishers()

    override suspend fun refreshIfStale(): EmptyResult<PublishersError> = publishers.refreshIfStale(Unit).mapError(PublishersError::Data)

    override suspend fun refresh(): EmptyResult<PublishersError> = publishers.refresh(Unit).mapError(PublishersError::Data)

    private companion object {
        /** News sites come and go rarely. */
        val CACHE_TTL = 1.days
    }
}