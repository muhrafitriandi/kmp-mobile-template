package com.yandey.kmplate.core.common.report

/** Reports problems that need attention after release. Each app shell implements it with its crash reporting service. */
interface CrashReporter {
    /** A caught exception that should never happen. Uncaught ones never arrive here: the crash reporting service catches them itself. */
    fun recordException(throwable: Throwable)

    /** A breadcrumb attached to the next report. */
    fun log(message: String)

    /** An opaque id, never an email or a name. `null` signs the user out of reports. */
    fun setUserId(userId: String?)
}