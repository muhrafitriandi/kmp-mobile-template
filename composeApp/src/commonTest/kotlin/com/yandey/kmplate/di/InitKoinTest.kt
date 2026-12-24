package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import com.yandey.kmplate.testEnvironment
import io.kotest.matchers.shouldBe
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test

class InitKoinTest {
    @AfterTest
    fun stop() {
        UnexpectedFailures.sendTo(null)
        stopKoin()
    }

    @Test
    fun whatAnErrorBoundaryReports_reachesTheAppsCrashReporter() {
        val crashReporter = FakeCrashReporter()
        startKoinGraph(testEnvironment) { modules(module { single<CrashReporter> { crashReporter } }) }

        val failure = IllegalStateException("unreadable")
        UnexpectedFailures.report(failure)

        crashReporter.exceptions shouldBe listOf(failure)
    }
}