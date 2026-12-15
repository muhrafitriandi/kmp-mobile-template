package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One attempt of a background-tasks sample task, written by its handler.
 *
 * @property id The row id, in insertion order.
 * @property task The sample task's name.
 * @property attempt The attempt number, from 1.
 * @property outcome How the attempt ended: succeeded, retried, failed or cancelled.
 * @property finishedAtMillis When it ended, in epoch millis.
 */
@Entity(tableName = "task_run_log")
data class TaskRunLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val task: String,
    val attempt: Int,
    val outcome: String,
    @ColumnInfo(name = "finished_at_millis") val finishedAtMillis: Long,
)