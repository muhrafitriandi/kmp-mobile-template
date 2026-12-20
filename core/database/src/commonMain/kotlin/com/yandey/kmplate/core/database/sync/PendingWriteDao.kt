package com.yandey.kmplate.core.database.sync

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

/** The outbox's queue. Bound to `PendingWriteStore` by [RoomPendingWriteStore]; features use that, never this DAO. */
@Dao
interface PendingWriteDao {
    /** Queues [write]; one with the same request key is already queued, so it is ignored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(write: PendingWriteEntity)

    /** The writes of [kind], oldest first. */
    @Query("SELECT * FROM pending_writes WHERE kind = :kind ORDER BY id")
    suspend fun pending(kind: String): List<PendingWriteEntity>

    /** Counts a failed attempt of write [id]. */
    @Query("UPDATE pending_writes SET attempts = attempts + 1 WHERE id = :id")
    suspend fun countAttempt(id: Long)

    /** Takes write [id] off the queue. */
    @Query("DELETE FROM pending_writes WHERE id = :id")
    suspend fun delete(id: Long)
}