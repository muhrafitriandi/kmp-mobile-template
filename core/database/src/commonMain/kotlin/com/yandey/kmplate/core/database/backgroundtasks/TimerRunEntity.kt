package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.yandey.kmplate.core.database.RowEnd
import com.yandey.kmplate.core.database.RowsLiveUntil

/**
 * The background-tasks sample's timer, as it counts: one row ([id] is always [SINGLE_ROW_ID]) for the latest attempt,
 * replaced when a new attempt starts and updated every second while it counts.
 *
 * @property id Always [SINGLE_ROW_ID].
 * @property runId The attempt's run id: a write from an older attempt matches no row.
 * @property attempt The attempt number, from 1.
 * @property totalSeconds How long the timer counts.
 * @property elapsedSeconds The seconds counted so far.
 * @property startedAtMillis When the attempt started, in epoch millis.
 * @property lastBeatAtMillis When the last second was counted (the start until then), in epoch millis.
 * @property ended How it ended: finished or cancelled; null while it counts, or when the process stopped mid-count.
 */
@RowsLiveUntil(RowEnd.REPLACED)
@Entity(tableName = "timer_run")
data class TimerRunEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "run_id") val runId: String,
    val attempt: Int,
    @ColumnInfo(name = "total_seconds") val totalSeconds: Int,
    @ColumnInfo(name = "elapsed_seconds") val elapsedSeconds: Int,
    @ColumnInfo(name = "started_at_millis") val startedAtMillis: Long,
    @ColumnInfo(name = "last_beat_at_millis") val lastBeatAtMillis: Long,
    val ended: String?,
) {
    /** The row id. */
    companion object {
        /** The id of the one row. */
        const val SINGLE_ROW_ID: Int = 0
    }
}