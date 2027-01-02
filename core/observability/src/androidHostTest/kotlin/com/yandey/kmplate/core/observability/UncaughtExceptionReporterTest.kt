package com.yandey.kmplate.core.observability

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

/** On the JVM, the real `Thread` default handler: a crash is logged and still reaches the previous handler. */
class UncaughtExceptionReporterTest {
    private val original: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    private val logged = mutableListOf<Throwable?>()
    private val logger = Logger(
        loggerConfigInit(
            object : LogWriter() {
                override fun log(
                    severity: Severity,
                    message: String,
                    tag: String,
                    throwable: Throwable?,
                ) {
                    logged += throwable
                }
            },
        ),
    )

    @AfterTest
    fun restore() = Thread.setDefaultUncaughtExceptionHandler(original)

    @Test
    fun anUncaughtException_isLoggedOnce_andStillReachesThePreviousHandler_evenAfterASecondInstall() {
        val reachedPrevious = mutableListOf<Throwable>()
        Thread.setDefaultUncaughtExceptionHandler { _, throwable -> reachedPrevious += throwable }

        UncaughtExceptionReporter(logger).install()
        UncaughtExceptionReporter(logger).install() // ignored: once per process
        val crash = IllegalStateException("boom")
        Thread { throw crash }.apply { start() }.join()

        logged shouldBe listOf(crash)
        reachedPrevious shouldBe listOf(crash)
    }
}