package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SafeDbCallTest {
    @Test
    fun success_returnsTheValue_includingNull() = runTest {
        safeDbCall { 42 } shouldBe Result.Success(42)
        safeDbCall<Int?> { null } shouldBe Result.Success(null)
    }

    @Test
    fun unexpectedExceptions_areUnknown() = runTest {
        safeDbCall { throw IllegalStateException("closed") } shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }

    @Test
    fun cancellation_isRethrown() = runTest {
        shouldThrow<CancellationException> { safeDbCall { throw CancellationException("left the screen") } }
    }

    @Test
    fun sqliteMessages_fullDiskIsRecognized_everythingElseIsUnknown() {
        (localErrorFor("Error code: 13, message: database or disk is full")) shouldBe DataError.Local.DISK_FULL
        localErrorFor("SQLITE_FULL") shouldBe DataError.Local.DISK_FULL
        localErrorFor("UNIQUE constraint failed: articles.id") shouldBe DataError.Local.UNKNOWN
        localErrorFor(null) shouldBe DataError.Local.UNKNOWN
    }
}