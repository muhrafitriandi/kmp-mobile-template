package com.yandey.kmplate.core.common.report

import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

class UnexpectedFailuresTest {
    @AfterTest
    fun disconnect() = UnexpectedFailures.sendTo(null)

    @Test
    fun aReport_goesToTheConnectedReporter_only() {
        val failure = IllegalStateException("bug")
        val first = RecordingCrashReporter()
        val second = RecordingCrashReporter()
        UnexpectedFailures.report(failure) // nobody connected: ignored
        UnexpectedFailures.sendTo(first)
        UnexpectedFailures.report(failure)
        UnexpectedFailures.sendTo(second)
        UnexpectedFailures.report(failure)

        first.exceptions shouldBe listOf(failure)
        second.exceptions shouldBe listOf(failure)
    }
}