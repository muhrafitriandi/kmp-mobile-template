package com.yandey.kmplate.core.observability

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.test.Test

class LoggingImplementationsTest {
    private data class Line(
        val severity: Severity,
        val tag: String,
        val message: String,
        val throwable: Throwable?,
    )

    private class RecordingLogWriter : LogWriter() {
        val lines = mutableListOf<Line>()

        override fun log(
            severity: Severity,
            message: String,
            tag: String,
            throwable: Throwable?,
        ) {
            lines += Line(severity, tag, message, throwable)
        }
    }

    private val writer = RecordingLogWriter()
    private val noRemote = RemoteCrashReporting(null)
    private val logger = Logger(loggerConfigInit(writer, minSeverity = Severity.Verbose))

    @Test
    fun recordException_logsAnErrorWithTheThrowable_underTheCrashTag() {
        val error = IllegalStateException("boom")

        CrashReporterImpl(logger, noRemote).recordException(error)

        val line = writer.lines.single()
        line.severity shouldBe Severity.Error
        line.tag shouldBe LogTags.CRASH
        line.throwable shouldBeSameInstanceAs error
    }

    @Test
    fun recordException_withoutAMessage_stillLogs() {
        CrashReporterImpl(logger, noRemote).recordException(IllegalStateException())

        writer.lines.size shouldBe 1
    }

    @Test
    fun analyticsEvents_areLoggedUnderTheAnalyticsTag_withTheirParams() {
        AnalyticsImpl(logger).logEvent("article_opened", mapOf("source" to "list"))

        val line = writer.lines.single()
        line.tag shouldBe LogTags.ANALYTICS
        withClue(line.message) { ("article_opened" in line.message && "source" in line.message) shouldBe true }
    }

    @Test
    fun theMinimumSeverity_dropsLowerLines() {
        val quiet = Logger(loggerConfigInit(writer, minSeverity = Severity.Warn))

        AnalyticsImpl(quiet).logEvent("ignored")
        CrashReporterImpl(quiet, noRemote).recordException(IllegalStateException("kept"))

        writer.lines.map { it.severity } shouldBe listOf(Severity.Error)
    }
}