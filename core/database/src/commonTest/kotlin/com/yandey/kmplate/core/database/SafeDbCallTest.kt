package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SafeDbCallTest {
    @Test
    fun success_returnsTheValue_includingNull() = runTest {
        assertEquals(Result.Success(42), safeDbCall { 42 })
        assertEquals(Result.Success(null), safeDbCall<Int?> { null })
    }

    @Test
    fun unexpectedExceptions_areUnknown() = runTest {
        assertEquals(Result.Failure(DataError.Local.UNKNOWN), safeDbCall { throw IllegalStateException("closed") })
    }

    @Test
    fun cancellation_isRethrown() = runTest {
        assertFailsWith<CancellationException> { safeDbCall { throw CancellationException("left the screen") } }
    }

    @Test
    fun sqliteMessages_fullDiskIsRecognized_everythingElseIsUnknown() {
        assertEquals(DataError.Local.DISK_FULL, localErrorFor("Error code: 13, message: database or disk is full"))
        assertEquals(DataError.Local.DISK_FULL, localErrorFor("SQLITE_FULL"))
        assertEquals(DataError.Local.UNKNOWN, localErrorFor("UNIQUE constraint failed: articles.id"))
        assertEquals(DataError.Local.UNKNOWN, localErrorFor(null))
    }
}