package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.work.AppWorkManager
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.observability.LogTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/** Initializes WorkManager from `Application.onCreate` (which Android runs before any worker), then schedules the periodic tasks. */
@Single
internal class BackgroundWorkImpl(
    private val workManager: AppWorkManager,
    private val scheduler: PeriodicScheduler,
    private val periodic: List<PeriodicTask>,
    private val runner: Lazy<TaskRunner>,
    private val crashReporter: CrashReporter,
    @Named(KoinQualifiers.APP_SCOPE) private val scope: CoroutineScope,
    logger: Logger,
) : BackgroundWork {
    private val logger = logger.withTag(LogTags.BACKGROUND)

    override fun start() {
        workManager.instance
        scope.launch { scheduleDeclared(periodic, runner.value, scheduler, logger, crashReporter) }
    }
}