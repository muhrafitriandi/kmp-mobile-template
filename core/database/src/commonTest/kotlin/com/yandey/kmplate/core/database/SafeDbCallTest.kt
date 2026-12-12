package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** The boundary contract (kmp-error-handling): the same four cases as `safeDataStoreCall`'s test. */
class SafeDbCallTest {
    @Test
    fun success_returnsTheValue_includingNull() = runTest {
        safeDbCall { 42 } shouldBe Result.Success(42)
        safeDbCall<Int?> { null } shouldBe Result.Success(null)
    }

    @Test
    fun cancellation_isRethrown() = runTest {
        shouldThrow<CancellationException> { safeDbCall { throw CancellationException("left the screen") } }
    }

    @Test
    fun aBug_isNotCaught_itCrashes() = runTest {
        shouldThrow<IllegalStateException> { safeDbCall { throw IllegalStateException("database closed") } }
    }
}