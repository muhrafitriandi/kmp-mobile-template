package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CancellationException
import okio.IOException

/** The error boundary of every DataStore store, the twin of `safeDbCall`. Bugs in the update lambda still crash. */
suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Result.Failure(localErrorFor(e.message))
}

/** "No space left on device" (ENOSPC) is the one I/O failure the user can fix. */
@PublishedApi
internal fun localErrorFor(message: String?): DataError.Local =
    if (message.orEmpty().contains(NO_SPACE_MESSAGE, ignoreCase = true)) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN

@PublishedApi
internal const val NO_SPACE_MESSAGE = "No space left"