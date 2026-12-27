package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.result.onFailure

/**
 * Starts background work once per process, from `initKoin`: Android initializes WorkManager (so work the system wakes
 * the process for finds its worker factory); iOS registers its two windows before launch finishes. Then every declared
 * [PeriodicTask] is scheduled again, off the main thread.
 */
interface BackgroundWork {
    /** Call exactly once per process, before the first screen. */
    fun start()

    /** Schedules every declared [PeriodicTask] again, as [start] does: for after `BackgroundScheduler.cancelAll()`. */
    suspend fun schedulePeriodic()
}

/**
 * Schedules every declared periodic task. One without a handler is a bug: it is reported and skipped, and the app's
 * graph test fails on it before release.
 */
internal suspend fun scheduleDeclared(
    periodic: List<PeriodicTask>,
    runner: TaskRunner,
    scheduler: PeriodicScheduler,
    logger: Logger,
    crashReporter: CrashReporter,
) {
    val handled = runner.definitions.map { it.type }.toSet()
    periodic.forEach { task ->
        if (task.definition.type !in handled) {
            crashReporter.recordException(IllegalStateException("Periodic task ${task.definition.type} has no handler"))
            return@forEach
        }
        scheduler.schedule(task).onFailure { logger.w { "${task.definition.type}: not scheduled ($it)" } }
    }
}