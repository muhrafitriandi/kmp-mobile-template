package com.yandey.kmplate.feature.publishers.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.publishers.PublisherDao
import com.yandey.kmplate.core.database.safeDbCall
import com.yandey.kmplate.feature.publishers.data.mapper.toDomain
import com.yandey.kmplate.feature.publishers.data.mapper.toEntity
import com.yandey.kmplate.feature.publishers.domain.model.Publisher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import kotlin.time.Instant

@Factory(binds = [PublisherLocalDataSource::class])
internal class PublisherLocalDataSourceImpl(private val dao: PublisherDao) : PublisherLocalDataSource {
    override fun observePublishers(): Flow<List<Publisher>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun storedAt(key: Unit): Result<Instant?, DataError.Local> = safeDbCall { dao.storedAtMillis()?.let(Instant::fromEpochMilliseconds) }

    override suspend fun save(item: List<Publisher>, storedAt: Instant): EmptyResult<DataError.Local> = safeDbCall { dao.replaceAll(item.map { it.toEntity(storedAt) }) }
}