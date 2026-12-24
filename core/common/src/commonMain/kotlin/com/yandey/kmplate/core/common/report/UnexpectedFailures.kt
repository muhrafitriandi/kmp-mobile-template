package com.yandey.kmplate.core.common.report

import kotlin.concurrent.Volatile

/**
 * Where an error boundary hands a failure that should never happen (ADR 0029): the user sees a typed error, and the
 * [CrashReporter] gets the cause. Process-wide, like the uncaught-exception hook, because the boundaries (`safeApiCall`,
 * `safeDbCall`, …) are top-level functions that nothing is injected into. `initKoin` connects it; before that, and in a
 * unit test that doesn't, a report goes nowhere.
 *
 * Never report an expected failure (offline, a timeout, a 4xx, a full disk), and never a message that can hold user data.
 */
object UnexpectedFailures {
    @Volatile
    private var reporter: CrashReporter? = null

    /** Sends every later report to [reporter]; null disconnects. */
    fun sendTo(reporter: CrashReporter?) {
        this.reporter = reporter
    }

    /** Reports [failure] once. The boundary that turns it into a typed error calls this, nobody after it. */
    fun report(failure: Throwable) {
        reporter?.recordException(failure)
    }
}