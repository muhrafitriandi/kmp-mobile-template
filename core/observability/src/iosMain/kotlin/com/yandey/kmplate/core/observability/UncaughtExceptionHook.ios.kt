package com.yandey.kmplate.core.observability

import kotlin.concurrent.AtomicInt
import kotlin.experimental.ExperimentalNativeApi

private val installed = AtomicInt(0)

@OptIn(ExperimentalNativeApi::class)
internal actual fun installUncaughtExceptionHook(report: (Throwable) -> Unit) {
    if (!installed.compareAndSet(0, 1)) return
    var previous: ReportUnhandledExceptionHook? = null
    previous = setUnhandledExceptionHook { throwable ->
        // The runtime terminates the process after the hook returns; the previous hook still runs first.
        try {
            report(throwable)
        } finally {
            previous?.invoke(throwable)
        }
    }
}