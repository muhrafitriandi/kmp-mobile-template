package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test

/** A file that fails: hard to cause on a real disk, so the [DataStore] is a stand-in that always throws. */
class DataStoreKeyValueStoreTest {
    private class FailingDataStore(private val failure: Exception) : DataStore<TestSettings> {
        override val data: Flow<TestSettings> = flow { throw failure }

        override suspend fun updateData(transform: suspend (t: TestSettings) -> TestSettings): TestSettings = throw failure
    }

    private fun storeFailingWith(failure: Exception) = DataStoreKeyValueStore(FailingDataStore(failure), TestSettings())

    @Test
    fun aReadThatFails_givesTheDefault_andIsReportedOnce() = runTest {
        val failure = IOException("Permission denied")

        unexpectedFailuresDuring { storeFailingWith(failure).current() shouldBe TestSettings() } shouldBe listOf(failure)
    }

    @Test
    fun aWriteThatFails_isReported_unlessTheDiskIsFull() = runTest {
        val denied = IOException("Permission denied")
        val full = IOException("No space left on device")

        unexpectedFailuresDuring { storeFailingWith(denied).update { it } shouldBe Result.Failure(DataError.Local.UNKNOWN) } shouldBe listOf(denied)
        unexpectedFailuresDuring { storeFailingWith(full).update { it } shouldBe Result.Failure(DataError.Local.DISK_FULL) } shouldBe emptyList()
    }

    @Test
    fun aBugInARead_isNotCaught() = runTest {
        shouldThrow<IllegalStateException> { storeFailingWith(IllegalStateException("bug")).current() }
    }
}