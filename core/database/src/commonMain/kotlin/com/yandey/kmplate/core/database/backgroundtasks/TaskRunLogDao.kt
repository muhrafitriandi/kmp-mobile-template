package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** The background-tasks sample's run log. */
@Dao
interface TaskRunLogDao {
    /** The newest runs first, at most [limit]. */
    @Query("SELECT * FROM task_run_log ORDER BY id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<TaskRunLogEntity>>

    /** Adds one run. */
    @Insert
    suspend fun insert(run: TaskRunLogEntity)

    /** Removes the runs that ended before [millis]; returns how many. */
    @Query("DELETE FROM task_run_log WHERE finished_at_millis < :millis")
    suspend fun deleteOlderThan(millis: Long): Int

    /** Empties the log. */
    @Query("DELETE FROM task_run_log")
    suspend fun deleteAll()
}