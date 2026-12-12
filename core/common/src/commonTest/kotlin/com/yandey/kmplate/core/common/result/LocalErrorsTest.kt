package com.yandey.kmplate.core.common.result

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class LocalErrorsTest {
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