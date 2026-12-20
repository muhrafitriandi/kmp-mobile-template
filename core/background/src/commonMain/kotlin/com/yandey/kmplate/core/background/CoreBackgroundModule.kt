package com.yandey.kmplate.core.background

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.observability.CrashReporter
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
@ComponentScan
@Configuration
class CoreBackgroundModule {
    /** A fresh runner per execution, over the handlers bound in the feature `data` modules. */
    @Factory
    fun taskRunner(
        handlers: List<BackgroundTaskHandler<*>>,
        logger: Logger,
        crashReporter: CrashReporter,
        clock: Clock,
    ): TaskRunner = createTaskRunner(handlers, logger, crashReporter, clock)
}