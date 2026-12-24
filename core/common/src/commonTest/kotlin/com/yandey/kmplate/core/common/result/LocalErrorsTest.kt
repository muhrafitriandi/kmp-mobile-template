package com.yandey.kmplate.core.common.result

import com.yandey.kmplate.core.common.report.RecordingCrashReporter
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

class LocalErrorsTest {
    @AfterTest
    fun disconnect() = UnexpectedFailures.sendTo(null)

    @Test
    fun aLocalFailure_isReportedOnce_unlessTheDiskIsFull() {
        val reporter = RecordingCrashReporter().also(UnexpectedFailures::sendTo)
        val constraint = IllegalStateException("UNIQUE constraint failed: articles.id")

        reportedLocalError(constraint) shouldBe DataError.Local.UNKNOWN
        reportedLocalError(IllegalStateException("database or disk is full")) shouldBe DataError.Local.DISK_FULL

        reporter.exceptions shouldBe listOf(constraint)
    }

    @Test
    fun aFullDisk_isRecognizedInSqliteAndFileMessages_inAnyCase() {
        listOf(
            "Error code: 13, message: database or disk is full",
            "SQLITE_FULL",
            "write failed: ENOSPC (No space left on device)",
            "no space left on device",
        ).forEach { message -> withClue(message) { localErrorFor(message) shouldBe DataError.Local.DISK_FULL } }
    }

    @Test
    fun anythingElse_isUnknown_includingNoMessage() {
        listOf("UNIQUE constraint failed: articles.id", "Permission denied", "", null).forEach { message ->
            withClue("message=[$message]") { localErrorFor(message) shouldBe DataError.Local.UNKNOWN }
        }
    }
}