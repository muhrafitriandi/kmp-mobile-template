package com.yandey.kmplate.core.observability

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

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
    private val logger = Logger(loggerConfigInit(writer, minSeverity = Severity.Verbose))

    @Test
    fun recordException_logsAnErrorWithTheThrowable_underTheCrashTag() {
        val error = IllegalStateException("boom")

        CrashReporterImpl(logger).recordException(error)

        val line = writer.lines.single()
        assertEquals(Severity.Error, line.severity)
        assertEquals(LogTags.CRASH, line.tag)
        assertSame(error, line.throwable)
    }

    @Test
    fun recordException_withoutAMessage_stillLogs() {
        CrashReporterImpl(logger).recordException(IllegalStateException())

        assertEquals(1, writer.lines.size)
    }

    @Test
    fun analyticsEvents_areLoggedUnderTheAnalyticsTag_withTheirParams() {
        AnalyticsImpl(logger).logEvent("article_opened", mapOf("source" to "list"))

        val line = writer.lines.single()
        assertEquals(LogTags.ANALYTICS, line.tag)
        assertTrue("article_opened" in line.message && "source" in line.message, line.message)
    }

    @Test
    fun theMinimumSeverity_dropsLowerLines() {
        val quiet = Logger(loggerConfigInit(writer, minSeverity = Severity.Warn))

        AnalyticsImpl(quiet).logEvent("ignored")
        CrashReporterImpl(quiet).recordException(IllegalStateException("kept"))

        assertEquals(listOf(Severity.Error), writer.lines.map { it.severity })
    }
}