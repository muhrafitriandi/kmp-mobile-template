package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import com.yandey.kmplate.testEnvironment
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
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

    /** Not when the first web page opens: a typo in env.properties has to show before anyone gets that far. */
    @Test
    fun aWrongAllowedSite_stopsTheAppAtStartUp() {
        val environment = EnvironmentConfig("test", mapOf("CORE_WEBVIEW_ALLOWED_SITES" to "https://help.example.com/faq"))

        val failure = shouldThrow<Exception> { startKoinGraph(environment) }

        generateSequence<Throwable>(failure) { it.cause }.last().message shouldContain "Invalid ALLOWED_SITES entries"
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