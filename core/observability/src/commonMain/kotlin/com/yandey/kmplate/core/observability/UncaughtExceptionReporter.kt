package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Logger
import org.koin.core.annotation.Single

/**
 * Logs every uncaught exception, then hands it to the handler that was there before, so the app still crashes as usual
 * (Android: `Thread.setDefaultUncaughtExceptionHandler`, iOS: `setUnhandledExceptionHook`). It doesn't call
 * `CrashReporter`: a crash reporting service has a handler of its own, which is one of those before, and would get the
 * crash twice. `initKoin` calls [install] once per process; later calls (tests start Koin many times) do nothing.
 */
@Single
class UncaughtExceptionReporter(logger: Logger) {
    private val logger = logger.withTag(LogTags.CRASH)

    /** Installs the hook. Safe to call more than once. */
    fun install() {
        installUncaughtExceptionHook { logger.e(it) { "Uncaught exception" } }
    }
}

/** Chains [report] in front of the current handler. Only the first call per process installs anything. */
internal expect fun installUncaughtExceptionHook(report: (Throwable) -> Unit)