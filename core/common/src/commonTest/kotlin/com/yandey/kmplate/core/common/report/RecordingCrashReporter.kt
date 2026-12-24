package com.yandey.kmplate.core.common.report

/** `core:testing`'s `FakeCrashReporter`, for this module: `core:testing` depends on it. */
internal class RecordingCrashReporter : CrashReporter {
    val exceptions = mutableListOf<Throwable>()

    override fun recordException(throwable: Throwable) {
        exceptions += throwable
    }

    override fun log(message: String) = Unit

    override fun setUserId(userId: String?) = Unit
}