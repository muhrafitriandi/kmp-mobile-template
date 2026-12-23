package com.yandey.kmplate.core.common.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result

/** The tests' [PendingWriteStore]: core:testing's FakePendingWriteStore depends on this module, so these tests keep their own. */
internal class InMemoryPendingWriteStore : PendingWriteStore {
    val writes = mutableListOf<PendingWrite>()
    var failWith: DataError.Local? = null
    private var lastId = 0L

    override suspend fun add(
        kind: String,
        payload: String,
        requestKey: String,
    ): EmptyResult<DataError.Local> {
        writes += PendingWrite(++lastId, kind, payload, requestKey, attempts = 0)
        return Result.Success(Unit)
    }

    override suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local> =
        failWith?.let { Result.Failure(it) } ?: Result.Success(writes.filter { it.kind == kind })

    override suspend fun countAttempt(id: Long): EmptyResult<DataError.Local> {
        val index = writes.indexOfFirst { it.id == id }
        if (index >= 0) writes[index] = writes[index].copy(attempts = writes[index].attempts + 1)
        return Result.Success(Unit)
    }

    override suspend fun remove(id: Long): EmptyResult<DataError.Local> {
        writes.removeAll { it.id == id }
        return Result.Success(Unit)
    }
}