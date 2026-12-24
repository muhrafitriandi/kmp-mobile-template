package com.yandey.kmplate.core.observability

import com.yandey.kmplate.core.common.report.CrashReporter
import org.koin.core.annotation.Single

/**
 * Sends every uncaught exception to [CrashReporter] first, then hands it to the platform's previous handler, so the app
 * still crashes as before (Android: `Thread.setDefaultUncaughtExceptionHandler`, iOS: `setUnhandledExceptionHook`).
 * `initKoin` calls [install] once per process; later calls (tests start Koin many times) do nothing.
 */
@Single
class UncaughtExceptionReporter(private val crashReporter: CrashReporter) {
    /** Installs the hook. Safe to call more than once. */
    fun install() {
        installUncaughtExceptionHook { crashReporter.recordException(it) }
    }
}

/** Chains [report] in front of the current handler. Only the first call per process installs anything. */
internal expect fun installUncaughtExceptionHook(report: (Throwable) -> Unit)