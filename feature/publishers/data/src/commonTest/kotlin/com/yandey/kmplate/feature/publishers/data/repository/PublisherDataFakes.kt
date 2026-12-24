package com.yandey.kmplate.feature.publishers.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.publishers.PublisherDao
import com.yandey.kmplate.core.database.publishers.PublisherEntity
import com.yandey.kmplate.feature.publishers.data.remote.PublisherRemoteDataSource
import com.yandey.kmplate.feature.publishers.data.remote.model.response.NewsInfoResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** Serves [names]; [failWith] makes every call fail; [gate] holds calls until completed. */
internal class FakePublisherRemoteDataSource(var names: List<String> = listOf("NASA", "ESA")) : PublisherRemoteDataSource {
    var requests = 0
    var failWith: DataError.Remote? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun fetchPublishers(): Result<NewsInfoResponse, DataError.Remote> {
        requests++
        gate?.await()
        return failWith?.let { Result.Failure(it) } ?: Result.Success(NewsInfoResponse(names))
    }
}

/** The table without Room: one row per name. */
internal class FakePublisherDao : PublisherDao {
    private val rows = MutableStateFlow<List<PublisherEntity>>(emptyList())

    override fun observeAll() = rows

    override suspend fun storedAtMillis(): Long? = rows.value.minOfOrNull { it.storedAtMillis }

    override suspend fun upsert(rows: List<PublisherEntity>) {
        this.rows.value = (rows + this.rows.value).distinctBy { it.name }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}