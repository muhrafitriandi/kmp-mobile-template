package com.yandey.kmplate.core.common.report

import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

class UnexpectedFailuresTest {
    private class Recorder : CrashReporter {
        val exceptions = mutableListOf<Throwable>()

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }

        override fun log(message: String) = Unit

        override fun setUserId(userId: String?) = Unit
    }

    @AfterTest
    fun disconnect() = UnexpectedFailures.sendTo(null)

    @Test
    fun aReport_goesToTheConnectedReporter_only() {
        val failure = IllegalStateException("bug")
        val first = Recorder()
        val second = Recorder()
        UnexpectedFailures.report(failure) // nobody connected: ignored
        UnexpectedFailures.sendTo(first)
        UnexpectedFailures.report(failure)
        UnexpectedFailures.sendTo(second)
        UnexpectedFailures.report(failure)

        first.exceptions shouldBe listOf(failure)
        second.exceptions shouldBe listOf(failure)
    }
}