package com.yandey.kmplate.core.observability

import com.yandey.kmplate.core.common.report.CrashReporter
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

/** On the JVM, the real `Thread` default handler: a crashing thread reaches the reporter and still the previous handler. */
class UncaughtExceptionReporterTest {
    private val original: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    private class RecordingCrashReporter : CrashReporter {
        val exceptions = mutableListOf<Throwable>()

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }

        override fun log(message: String) = Unit

        override fun setUserId(userId: String?) = Unit
    }

    @AfterTest
    fun restore() = Thread.setDefaultUncaughtExceptionHandler(original)

    @Test
    fun anUncaughtException_isReportedOnce_andStillReachesThePreviousHandler_evenAfterASecondInstall() {
        val reachedPrevious = mutableListOf<Throwable>()
        Thread.setDefaultUncaughtExceptionHandler { _, throwable -> reachedPrevious += throwable }
        val reporter = RecordingCrashReporter()

        UncaughtExceptionReporter(reporter).install()
        UncaughtExceptionReporter(RecordingCrashReporter()).install() // ignored: once per process
        val crash = IllegalStateException("boom")
        Thread { throw crash }.apply { start() }.join()

        reporter.exceptions shouldBe listOf(crash)
        reachedPrevious shouldBe listOf(crash)
    }
}