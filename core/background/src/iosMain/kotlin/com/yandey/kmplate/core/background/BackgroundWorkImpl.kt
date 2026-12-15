package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.queue.TaskQueueScheduler
import com.yandey.kmplate.core.background.window.BackgroundWindows
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.observability.LogTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * Registers the two windows synchronously (Apple requires it before launch finishes), then releases tasks a dead
 * process left running and schedules the periodic tasks, which also submits the windows again.
 */
@Single
internal class BackgroundWorkImpl(
    private val windows: BackgroundWindows,
    private val queue: TaskQueueScheduler,
    private val scheduler: PeriodicScheduler,
    private val periodic: List<PeriodicTask>,
    private val runner: Lazy<TaskRunner>,
    private val crashReporter: CrashReporter,
    @Named(KoinQualifiers.APP_SCOPE) private val scope: CoroutineScope,
    logger: Logger,
) : BackgroundWork {
    private val logger = logger.withTag(LogTags.BACKGROUND)

    override fun start() {
        windows.register()
        scope.launch {
            queue.recover().onFailure { logger.w { "queue not recovered ($it)" } }
            scheduleDeclared(periodic, runner.value, scheduler, logger, crashReporter)
        }
    }
}