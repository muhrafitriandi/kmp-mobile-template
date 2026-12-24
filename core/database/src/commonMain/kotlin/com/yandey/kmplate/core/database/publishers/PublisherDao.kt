package com.yandey.kmplate.core.database.publishers

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** The `publisher` table. Reads are flows, so the UI follows every write (kmp-data-layer: Room is the source of truth). */
@Dao
interface PublisherDao {
    /** Every row, by id. */
    @Query("SELECT * FROM `publisher` ORDER BY id")
    fun observeAll(): Flow<List<PublisherEntity>>

    /** Inserts the rows, or replaces those with the same id. */
    @Upsert
    suspend fun upsert(rows: List<PublisherEntity>)

    /** Deletes every row. */
    @Query("DELETE FROM `publisher`")
    suspend fun deleteAll()
}