package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** The background-tasks sample's timer: the latest attempt, written while it counts. */
@Dao
interface TimerRunDao {
    /** The latest attempt, or null before the first. Emits on every counted second. */
    @Query("SELECT * FROM timer_run WHERE id = 0")
    fun observe(): Flow<TimerRunEntity?>

    /** Starts an attempt: replaces the previous one. */
    @Upsert
    suspend fun start(run: TimerRunEntity)

    /** Counts a second of the attempt [runId]; returns 0 when a newer attempt replaced it. */
    @Query("UPDATE timer_run SET elapsed_seconds = :elapsedSeconds, last_beat_at_millis = :atMillis WHERE run_id = :runId")
    suspend fun beat(
        runId: String,
        elapsedSeconds: Int,
        atMillis: Long,
    ): Int

    /** Ends the attempt [runId] with [ended]; returns 0 when a newer attempt replaced it. */
    @Query("UPDATE timer_run SET ended = :ended WHERE run_id = :runId")
    suspend fun end(runId: String, ended: String): Int

    /** Forgets the timer. */
    @Query("DELETE FROM timer_run")
    suspend fun deleteAll()
}