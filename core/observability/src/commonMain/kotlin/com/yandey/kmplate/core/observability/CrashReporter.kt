package com.yandey.kmplate.core.observability

/** Reports problems that need attention after release. A vendor SDK implements it later, through an ADR. */
interface CrashReporter {
    /** A caught exception that should never happen. Uncaught exceptions arrive here too, through `UncaughtExceptionReporter`. */
    fun recordException(throwable: Throwable)

    /** A breadcrumb attached to the next report. */
    fun log(message: String)

    /** An opaque id, never an email or a name. `null` signs the user out of reports. */
    fun setUserId(userId: String?)
}