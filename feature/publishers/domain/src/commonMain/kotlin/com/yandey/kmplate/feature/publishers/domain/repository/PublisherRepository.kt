package com.yandey.kmplate.feature.publishers.domain.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import com.yandey.kmplate.feature.publishers.domain.model.PublishersError
import kotlinx.coroutines.flow.Flow

/** Offline-first (kmp-data-layer): observing reads the local copy and never fails; commands talk to the server. */
interface PublisherRepository {
    fun observePublishers(): Flow<List<Publisher>>

    /** Loads the publishers when none are stored or the stored ones are old; otherwise makes no request. */
    suspend fun refreshIfStale(): EmptyResult<PublishersError>

    /** Loads the publishers again and replaces the local copy. */
    suspend fun refresh(): EmptyResult<PublishersError>
}