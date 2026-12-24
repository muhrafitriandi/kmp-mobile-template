package com.yandey.kmplate.core.testing.report

import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.report.UnexpectedFailures

/** Records what is reported: the exceptions, the breadcrumbs and the last user id. */
class FakeCrashReporter : CrashReporter {
    val exceptions = mutableListOf<Throwable>()
    val breadcrumbs = mutableListOf<String>()
    var userId: String? = null
        private set

    override fun recordException(throwable: Throwable) {
        exceptions += throwable
    }

    override fun log(message: String) {
        breadcrumbs += message
    }

    override fun setUserId(userId: String?) {
        this.userId = userId
    }
}

/** Everything an error boundary reports to [UnexpectedFailures] while [block] runs. */
suspend fun unexpectedFailuresDuring(block: suspend () -> Unit): List<Throwable> {
    val reporter = FakeCrashReporter()
    UnexpectedFailures.sendTo(reporter)
    try {
        block()
    } finally {
        UnexpectedFailures.sendTo(null)
    }
    return reporter.exceptions
}