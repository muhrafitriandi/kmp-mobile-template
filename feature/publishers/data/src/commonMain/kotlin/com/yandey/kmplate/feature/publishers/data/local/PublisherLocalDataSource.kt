package com.yandey.kmplate.feature.publishers.data.local

import com.yandey.kmplate.core.common.cache.LocalItemStore
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import kotlinx.coroutines.flow.Flow

/** The stored publishers. The whole list is saved and gets old as one, so it is one item with one key: [Unit]. */
internal interface PublisherLocalDataSource : LocalItemStore<Unit, List<Publisher>> {
    fun observePublishers(): Flow<List<Publisher>>
}