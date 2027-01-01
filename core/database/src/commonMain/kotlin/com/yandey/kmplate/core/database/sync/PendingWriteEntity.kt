package com.yandey.kmplate.core.database.sync

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.yandey.kmplate.core.database.RowEnd
import com.yandey.kmplate.core.database.RowsLiveUntil

/**
 * One write waiting for the server (ADR 0027): the outbox's queue, shared by every feature and told apart by [kind].
 *
 * @property id Its place in the queue: writes are sent in id order.
 * @property kind The feature's queue, e.g. `registration.profile`.
 * @property payload The write as the feature encoded it, encrypted by `RoomPendingWriteStore`.
 * @property requestKey The idempotency key sent with every attempt; unique, so one write is never queued twice.
 * @property attempts How many attempts failed in a way a retry can fix.
 */
@RowsLiveUntil(RowEnd.SENT)
@Entity(tableName = "pending_writes", indices = [Index("kind"), Index(value = ["request_key"], unique = true)])
data class PendingWriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val payload: String,
    @ColumnInfo(name = "request_key") val requestKey: String,
    val attempts: Int = 0,
)