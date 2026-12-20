package com.yandey.kmplate.core.common.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.isTransient
import com.yandey.kmplate.core.common.result.onSuccess
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * A write kept on the device until the server confirms it.
 *
 * @property id Its place in the queue: writes are sent in id order.
 * @property kind Which feature's [Outbox] it belongs to, e.g. `registration.profile`. Stored: never rename one after release.
 * @property payload The write as the feature encoded it, usually JSON.
 * @property requestKey The idempotency key sent with every attempt, so a retry after a lost response never saves twice.
 * @property attempts How many attempts failed in a way that a retry can fix.
 */
data class PendingWrite(
    val id: Long,
    val kind: String,
    val payload: String,
    val requestKey: String,
    val attempts: Int,
)

/** The device side of an [Outbox]. `core:database` binds it to the `pending_writes` table in `AppDatabase`. */
interface PendingWriteStore {
    /** Queues a write of [kind] after the ones already queued. */
    suspend fun add(
        kind: String,
        payload: String,
        requestKey: String,
    ): EmptyResult<DataError.Local>

    /** The queued writes of [kind], oldest first. */
    suspend fun pending(kind: String): Result<List<PendingWrite>, DataError.Local>

    /** Counts a failed attempt of write [id], which stays queued for a retry. */
    suspend fun countAttempt(id: Long): EmptyResult<DataError.Local>

    /** Takes write [id] off the queue: it was sent, or refused for good. */
    suspend fun remove(id: Long): EmptyResult<DataError.Local>
}

/** The server side of an [Outbox]: the feature's call, and what it does when the server refuses a write for good. */
interface PendingWriteSender {
    /** Sends [payload] with [requestKey]; the server answers a repeated key with its first answer and saves nothing again. */
    suspend fun send(payload: String, requestKey: String): EmptyResult<DataError>

    /** The server refused [payload] with [error], which no retry changes. The write is off the queue: undo what showed it as saved. */
    suspend fun onRejected(payload: String, error: DataError)
}

/**
 * Writes that reach the server even when the device was offline when the user saved (ADR 0027, kmp-data-layer "Offline
 * writes"). A feature [add]s a write when sending it failed for a reason a retry can fix ([isTransient]), with the request key
 * of that first attempt, and its background task calls [sendPending] once the network is back.
 *
 * @param kind the feature's queue, e.g. `registration.profile`: one sender sends every write of it
 */
class Outbox(
    private val kind: String,
    private val store: PendingWriteStore,
) {
    /** Queues [payload] to be sent with [requestKey]: the key of the attempt that failed, so a request that did arrive isn't saved twice. */
    suspend fun add(payload: String, requestKey: String): EmptyResult<DataError.Local> = store.add(kind, payload, requestKey)

    /**
     * Sends the queued writes in order. A sent write is removed, and so is a refused one, after [PendingWriteSender.onRejected].
     * A failure a retry can fix stops the run with that error: the write and the ones after it stay queued, in order, for the
     * background task's next attempt. Two runs at once are safe: a write sent twice carries the same request key.
     */
    suspend fun sendPending(sender: PendingWriteSender): EmptyResult<DataError> = store.pending(kind).flatMap { writes -> sendInOrder(writes, sender) }

    private suspend fun sendInOrder(writes: List<PendingWrite>, sender: PendingWriteSender): EmptyResult<DataError> {
        for (write in writes) {
            val result = send(write, sender)
            if (result is Result.Failure) return result
        }
        return Result.Success(Unit)
    }

    private suspend fun send(write: PendingWrite, sender: PendingWriteSender): EmptyResult<DataError> = when (val sent = sender.send(write.payload, write.requestKey)) {
        is Result.Success -> store.remove(write.id)

        is Result.Failure -> if (sent.error.isTransient) {
            store.countAttempt(write.id).flatMap { sent }
        } else {
            store.remove(write.id).onSuccess { sender.onRejected(write.payload, sent.error) }
        }
    }
}

/** A new request key: a random UUID, one per write, kept with it across retries ([Outbox.add]). */
@OptIn(ExperimentalUuidApi::class)
fun newRequestKey(): String = Uuid.random().toString()