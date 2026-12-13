package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.localErrorFor
import kotlinx.coroutines.CancellationException
import okio.IOException

/**
 * The error boundary of every DataStore file (kmp-error-handling, "The boundary contract"): cancellation is rethrown, a
 * file I/O failure becomes a [DataError.Local] (a full disk is `DISK_FULL`), and anything else, a bug in an update
 * lambda included, crashes. `KeyValueStore.update` already wraps its write in it.
 */
public suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Result.Failure(localErrorFor(e.message))
}