package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Logger
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.common.report.CrashReporter
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class CrashReporterImplTest {
    private val sent = mutableListOf<Any?>()
    private val service = object : CrashReporter {
        override fun recordException(throwable: Throwable) {
            sent += throwable
        }

        override fun log(message: String) {
            sent += message
        }

        override fun setUserId(userId: String?) {
            sent += userId
        }
    }

    @Test
    fun everyReport_reachesTheServiceOfTheApp_once() {
        val reporter = CrashReporterImpl(Logger(loggerConfigInit()), RemoteCrashReporting(service))
        val failure = IllegalStateException("boom")

        reporter.log("Screen: Articles")
        reporter.setUserId("42")
        reporter.setUserId(null)
        reporter.recordException(failure)

        sent shouldBe listOf("Screen: Articles", "42", null, failure)
    }
}