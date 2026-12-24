package com.yandey.kmplate.feature.publishers.data.mapper

import com.yandey.kmplate.core.database.publishers.PublisherEntity
import com.yandey.kmplate.feature.publishers.data.remote.model.response.NewsInfoResponse
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import kotlin.time.Instant

internal fun NewsInfoResponse.toDomain(): List<Publisher> = newsSites.map(::Publisher)

internal fun Publisher.toEntity(storedAt: Instant): PublisherEntity = PublisherEntity(name = name, storedAtMillis = storedAt.toEpochMilliseconds())

internal fun PublisherEntity.toDomain(): Publisher = Publisher(name)