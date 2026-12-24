package com.yandey.kmplate.core.database.publishers

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** The `publisher` table. Reads are flows, so the UI follows every write (kmp-data-layer: Room is the source of truth). */
@Dao
interface PublisherDao {
    /** Every publisher, by name. */
    @Query("SELECT * FROM `publisher` ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<PublisherEntity>>

    /** When the list was last stored, in epoch millis; null while nothing is. */
    @Query("SELECT MIN(stored_at_millis) FROM `publisher`")
    suspend fun storedAtMillis(): Long?

    /** The list becomes exactly [rows], in one transaction: a publisher the server dropped goes away. */
    @Transaction
    suspend fun replaceAll(rows: List<PublisherEntity>) {
        deleteAll()
        upsert(rows)
    }

    /** Inserts the rows, or replaces those with the same name. */
    @Upsert
    suspend fun upsert(rows: List<PublisherEntity>)

    /** Deletes every row. Only [replaceAll] calls it. */
    @Query("DELETE FROM `publisher`")
    suspend fun deleteAll()
}