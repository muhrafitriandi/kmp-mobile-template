package com.yandey.kmplate.core.background.di

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.background.createTaskRunner
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.startup.Preload
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module
import kotlin.time.Clock

/**
 * The bindings of `core:background`: the runner over every feature's handlers (list injection). The platform
 * schedulers are bound in androidMain / iosMain (kmp-background-work).
 */
@Module
@ComponentScan("com.yandey.kmplate.core.background")
@Configuration
class CoreBackgroundModule {
    /** A fresh runner per execution, over the handlers bound in the feature `data` modules. */
    @Factory
    fun taskRunner(
        handlers: List<BackgroundTaskHandler<*>>,
        logger: Logger,
        crashReporter: CrashReporter,
        clock: Clock,
        preloads: List<Preload>,
    ): TaskRunner = createTaskRunner(handlers, logger, crashReporter, clock, preloads)
}