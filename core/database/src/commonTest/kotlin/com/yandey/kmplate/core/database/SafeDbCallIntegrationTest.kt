package com.yandey.kmplate.core.database

import androidx.sqlite.SQLiteException
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** The real `SQLiteException` (a framework class on Android, so device and simulator only: `*IntegrationTest`). */
class SafeDbCallIntegrationTest {
    @Test
    fun aSqliteFailure_isALocalError_andAFullDiskIsDiskFull() = runTest {
        safeDbCall { throw SQLiteException("database or disk is full (code 13 SQLITE_FULL)") } shouldBe Result.Failure(DataError.Local.DISK_FULL)
        safeDbCall { throw SQLiteException("UNIQUE constraint failed: articles.id") } shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }
}