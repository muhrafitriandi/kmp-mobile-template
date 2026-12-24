package com.yandey.kmplate.core.database.sync

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.getOrElse
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.common.sync.PendingWrite
import com.yandey.kmplate.core.common.sync.PendingWriteStore
import com.yandey.kmplate.core.database.EncryptedColumn
import com.yandey.kmplate.core.database.safeDbCall
import org.koin.core.annotation.Single

/**
 * The outbox's queue in `AppDatabase` (ADR 0027): the one [PendingWriteStore] of the app, for every feature's `Outbox`.
 * What the user typed waits here, so the payload is encrypted (ADR 0030). A write whose key is lost can never be sent: it
 * is taken off the queue and reported, so it doesn't hold back the ones after it.
 */
@Single
internal class RoomPendingWriteStore(
    private val dao: PendingWriteDao,
    cipher: DataCipher,
) : PendingWriteStore {
    private val payloads = EncryptedColumn("pending_writes.payload", cipher)

    override suspend fun add(
        kind: String,
        payload: String,
        requestKey: String,
    ): EmptyResult<DataError.Local> = payloads.encrypt(payload).flatMap { encrypted ->
        safeDbCall { dao.insert(PendingWriteEntity(kind = kind, payload = encrypted, requestKey = requestKey)) }
    }

    override suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local> = safeDbCall { dao.pending(kind) }.flatMap { rows ->
        val writes = rows.mapNotNull { row ->
            val payload = payloads.decrypt(row.payload).getOrElse { error ->
                if (error != DataError.Local.NOT_FOUND) return Result.Failure(error)
                drop(row)
                null
            }
            payload?.let { PendingWrite(row.id, row.kind, it, row.requestKey, row.attempts) }
        }
        Result.Success(writes)
    }

    private suspend fun drop(row: PendingWriteEntity) {
        remove(row.id)
        UnexpectedFailures.report(LostWriteException(row.kind))
    }

    override suspend fun countAttempt(id: Long): EmptyResult<DataError.Local> = safeDbCall { dao.countAttempt(id) }

    override suspend fun remove(id: Long): EmptyResult<DataError.Local> = safeDbCall { dao.delete(id) }
}

/** A queued write of [kind] was dropped because its encryption key is gone. */
internal class LostWriteException(kind: String) : Exception("A pending $kind write can't be decrypted")