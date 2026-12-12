package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test

/** The boundary contract (kmp-error-handling): the same cases as `safeDbCall`'s tests. */
class SafeDataStoreCallTest {
    @Test
    fun success_returnsTheValue_includingNull() = runTest {
        safeDataStoreCall { 1 } shouldBe Result.Success(1)
        safeDataStoreCall<Int?> { null } shouldBe Result.Success(null)
    }

    @Test
    fun anIoFailure_isALocalError_andAFullDiskIsDiskFull() = runTest {
        safeDataStoreCall { throw IOException("write failed: ENOSPC (No space left on device)") } shouldBe Result.Failure(DataError.Local.DISK_FULL)
        safeDataStoreCall { throw IOException("Permission denied") } shouldBe Result.Failure(DataError.Local.UNKNOWN)
    }

    @Test
    fun cancellation_isRethrown() = runTest {
        shouldThrow<CancellationException> { safeDataStoreCall { throw CancellationException() } }
    }

    @Test
    fun aBug_isNotCaught_itCrashes() = runTest {
        shouldThrow<IllegalStateException> { safeDataStoreCall { throw IllegalStateException("bug in an update lambda") } }
    }
}