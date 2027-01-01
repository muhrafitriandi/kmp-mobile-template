package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.yandey.kmplate.core.database.RowEnd
import com.yandey.kmplate.core.database.RowsLiveUntil

/**
 * One thing that happened to a background-tasks sample task: scheduled, started, retried, failed, cancelled, … Written by
 * the repository (what the user asked for) and by the task's handler (what the task did).
 *
 * @property id The row id, in insertion order.
 * @property task The sample task's name.
 * @property kind What happened, in lowercase.
 * @property attempt The attempt it belongs to, from 1, or null for what happened before a run (scheduled, refused, …).
 * @property amount A number the kind carries: a delay in seconds, or how many rows a cleanup removed. Null when it has none.
 * @property detail Text the kind carries, such as why the platform refused. Null when it has none.
 * @property atMillis When it happened, in epoch millis.
 */
@RowsLiveUntil(RowEnd.TOO_OLD)
@Entity(tableName = "task_event")
data class TaskEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val task: String,
    val kind: String,
    val attempt: Int? = null,
    val amount: Long? = null,
    val detail: String? = null,
    @ColumnInfo(name = "at_millis") val atMillis: Long,
)