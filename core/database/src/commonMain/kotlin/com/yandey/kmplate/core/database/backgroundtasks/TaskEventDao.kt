package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** What happened to the background-tasks sample's tasks. */
@Dao
interface TaskEventDao {
    /** [task]'s newest events first, at most [limit]. */
    @Query("SELECT * FROM task_event WHERE task = :task ORDER BY id DESC LIMIT :limit")
    fun observeLatest(task: String, limit: Int): Flow<List<TaskEventEntity>>

    /** Adds one event. */
    @Insert
    suspend fun insert(event: TaskEventEntity)

    /** Removes the events that happened before [millis]; returns how many. */
    @Query("DELETE FROM task_event WHERE at_millis < :millis")
    suspend fun deleteOlderThan(millis: Long): Int

    /** Forgets every event. */
    @Query("DELETE FROM task_event")
    suspend fun deleteAll()
}