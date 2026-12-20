package com.yandey.kmplate.core.testing.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.sync.PendingWrite
import com.yandey.kmplate.core.common.sync.PendingWriteStore

/**
 * An in-memory [PendingWriteStore] that behaves like the `pending_writes` table: ids grow, writes come back oldest first.
 * [writes] shows the queue; [failWith] makes every call fail, like a full disk.
 */
class FakePendingWriteStore : PendingWriteStore {
    val writes = mutableListOf<PendingWrite>()
    var failWith: DataError.Local? = null
    private var lastId = 0L

    override suspend fun add(
        kind: String,
        payload: String,
        requestKey: String,
    ): EmptyResult<DataError.Local> = write {
        writes += PendingWrite(id = ++lastId, kind = kind, payload = payload, requestKey = requestKey, attempts = 0)
    }

    override suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local> =
        failWith?.let { Result.Failure(it) } ?: Result.Success(writes.filter { it.kind == kind }.sortedBy { it.id })

    override suspend fun countAttempt(id: Long): EmptyResult<DataError.Local> = write {
        val index = writes.indexOfFirst { it.id == id }
        if (index >= 0) writes[index] = writes[index].copy(attempts = writes[index].attempts + 1)
    }

    override suspend fun remove(id: Long): EmptyResult<DataError.Local> = write { writes.removeAll { it.id == id } }

    private inline fun write(change: () -> Unit): EmptyResult<DataError.Local> = failWith?.let { Result.Failure(it) } ?: Result.Success(change())
}