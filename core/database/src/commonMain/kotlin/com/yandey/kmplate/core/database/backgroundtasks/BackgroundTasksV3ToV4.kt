package com.yandey.kmplate.core.database.backgroundtasks

import androidx.room3.DeleteTable
import androidx.room3.migration.AutoMigrationSpec

/**
 * v3 → v4: the run log (one row per finished attempt) becomes the event log (`task_event`, one row per thing that
 * happened, scheduling included), and `timer_run` is added. The old rows are a sample's demo runs: they are dropped, not
 * copied.
 */
@DeleteTable(tableName = "task_run_log")
class BackgroundTasksV3ToV4 : AutoMigrationSpec