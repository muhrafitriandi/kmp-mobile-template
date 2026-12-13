package com.yandey.kmplate.core.database

import androidx.sqlite.SQLiteException
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.localErrorFor
import kotlinx.coroutines.CancellationException

/**
 * The error boundary of every local data source on Room (kmp-error-handling, "The boundary contract"): cancellation is
 * rethrown, a SQLite failure becomes a [DataError.Local] (a full disk is `DISK_FULL`), and anything else is a bug that
 * crashes. `SQLiteException` is `android.database.SQLException` on Android, so the framework's `SQLiteFullException` is
 * caught too.
 */
public suspend inline fun <T> safeDbCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: SQLiteException) {
    Result.Failure(localErrorFor(e.message))
}