package com.yandey.kmplate.core.observability

import java.util.concurrent.atomic.AtomicBoolean

private val installed = AtomicBoolean(false)

internal actual fun installUncaughtExceptionHook(report: (Throwable) -> Unit) {
    if (!installed.compareAndSet(false, true)) return
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        // Reporting must never stop the crash: the previous handler (the system one kills the process) always runs.
        try {
            report(throwable)
        } finally {
            previous?.uncaughtException(thread, throwable)
        }
    }
}