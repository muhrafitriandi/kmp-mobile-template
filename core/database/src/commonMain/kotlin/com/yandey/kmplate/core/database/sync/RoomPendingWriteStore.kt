package com.yandey.kmplate.core.database.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.sync.PendingWrite
import com.yandey.kmplate.core.common.sync.PendingWriteStore
import com.yandey.kmplate.core.database.safeDbCall
import org.koin.core.annotation.Single

/** The outbox's queue in `AppDatabase` (ADR 0027): the one [PendingWriteStore] of the app, for every feature's `Outbox`. */
@Single
internal class RoomPendingWriteStore(private val dao: PendingWriteDao) : PendingWriteStore {
    override suspend fun add(
        kind: String,
        payload: String,
        requestKey: String,
    ): EmptyResult<DataError.Local> = safeDbCall { dao.insert(PendingWriteEntity(kind = kind, payload = payload, requestKey = requestKey)) }

    override suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local> = safeDbCall {
        dao.pending(kind).map { PendingWrite(it.id, it.kind, it.payload, it.requestKey, it.attempts) }
    }

    override suspend fun countAttempt(id: Long): EmptyResult<DataError.Local> = safeDbCall { dao.countAttempt(id) }

    override suspend fun remove(id: Long): EmptyResult<DataError.Local> = safeDbCall { dao.delete(id) }
}