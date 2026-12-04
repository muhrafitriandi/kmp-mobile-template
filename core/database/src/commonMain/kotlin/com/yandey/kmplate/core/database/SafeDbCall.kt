package com.yandey.kmplate.core.database

import androidx.sqlite.SQLiteException
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CancellationException

/** The error boundary of every local data source on Room (kmp-error-handling skill, "Who catches what" section). */
@Suppress("TooGenericExceptionCaught", "SwallowedException") // the boundary: anything Room or SQLite throws becomes a DataError.Local
suspend inline fun <T> safeDbCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: SQLiteException) {
    Result.Failure(e.toLocalError())
} catch (e: Exception) {
    Result.Failure(DataError.Local.UNKNOWN)
}

/** SQLite reports a full disk as SQLITE_FULL ("database or disk is full"); everything else can't be acted on by the user. */
@PublishedApi
internal fun SQLiteException.toLocalError(): DataError.Local = localErrorFor(message)

// Separate from the exception: on Android SQLiteException is a framework class, so host tests can only check the message logic.
internal fun localErrorFor(message: String?): DataError.Local =
    if (SqliteMessages.DISK_FULL.any { message.orEmpty().contains(it) }) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN

@PublishedApi
internal object SqliteMessages {
    val DISK_FULL = listOf("SQLITE_FULL", "disk is full")
}