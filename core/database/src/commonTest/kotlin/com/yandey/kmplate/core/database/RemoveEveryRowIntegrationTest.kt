package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.sync.PendingWriteEntity
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.fileDatabaseBuilder
import com.yandey.kmplate.core.testing.database.testDatabasePath
import com.yandey.kmplate.core.testing.storage.fileHolds
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** What is left in the files of a database once its rows are removed (ADR 0042). */
@OptIn(ExperimentalCoroutinesApi::class)
class RemoveEveryRowIntegrationTest {
    @Test
    fun theTextOfARemovedRow_isGoneFromTheFilesToo() = runTest {
        val path = testDatabasePath("remove_every_row.db")
        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        val filesWithTheText = { listOf("", "-wal", "-journal").map { path + it }.filter { fileHolds(it, "ada@example.com") } }
        try {
            repeat(50) { db.pendingWriteDao().insert(PendingWriteEntity(kind = "test", payload = "ada@example.com", requestKey = "key$it")) }
            filesWithTheText().shouldNotBeEmpty()

            db.removeEveryRow() shouldBe Result.Success(Unit)

            db.pendingWriteDao().pending("test").shouldBeEmpty()
            filesWithTheText().shouldBeEmpty()
        } finally {
            db.close()
        }
    }
}