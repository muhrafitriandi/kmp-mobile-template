package com.yandey.kmplate.core.background.di

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.createTaskRunner
import com.yandey.kmplate.core.observability.CrashReporter
import org.koin.core.annotation.Factory
import kotlin.time.Clock

/** A fresh runner per execution, over every feature's handlers (list injection). The platform schedulers are bound in androidMain / iosMain. */
@Factory
fun taskRunner(
    handlers: List<BackgroundTaskHandler<*>>,
    logger: Logger,
    crashReporter: CrashReporter,
    clock: Clock,
): TaskRunner = createTaskRunner(handlers, logger, crashReporter, clock)