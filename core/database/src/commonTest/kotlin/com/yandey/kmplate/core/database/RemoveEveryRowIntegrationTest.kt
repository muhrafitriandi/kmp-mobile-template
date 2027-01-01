package com.yandey.kmplate.core.database

import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteStatement
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.core.database.articles.ArticlePageStateEntity
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventEntity
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.core.database.publishers.PublisherEntity
import com.yandey.kmplate.core.database.sync.PendingWriteEntity
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.fileDatabaseBuilder
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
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

    @Test
    fun everyTable_isEmpty_whoeverOwnsIt() = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.pendingWriteDao().insert(PendingWriteEntity(kind = "test", payload = "payload", requestKey = "key"))
            // sample:start articles backgroundtasks publishers
            db.articleDao().replaceAll(
                listOf(ArticleEntity(1, "Title", "Summary", null, "Site", "https://example.com", null, position = 0, storedAtMillis = 1)),
                ArticlePageStateEntity(nextOffset = null, refreshedAtMillis = 1),
            )
            db.taskEventDao().insert(TaskEventEntity(task = "Once", kind = "started", atMillis = 1))
            db.timerRunDao().start(TimerRunEntity(runId = "run", attempt = 1, totalSeconds = 60, elapsedSeconds = 0, startedAtMillis = 1, lastBeatAtMillis = 1, ended = null))
            db.publisherDao().replaceAll(listOf(PublisherEntity("NASA", storedAtMillis = 1)))
            // sample:end
            val tables = db.column("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%'") { it.getText(0) }
            val filled = suspend { tables.filter { table -> db.column("SELECT COUNT(*) FROM `$table`") { it.getLong(0) }.single() > 0 } }
            filled().shouldNotBeEmpty()

            db.removeEveryRow() shouldBe Result.Success(Unit)

            filled().shouldBeEmpty()
        } finally {
            db.close()
        }
    }

    private suspend fun <T> AppDatabase.column(sql: String, read: (SQLiteStatement) -> T): List<T> = useReaderConnection { connection ->
        connection.usePrepared(sql) { rows -> buildList { while (rows.step()) add(read(rows)) } }
    }
}