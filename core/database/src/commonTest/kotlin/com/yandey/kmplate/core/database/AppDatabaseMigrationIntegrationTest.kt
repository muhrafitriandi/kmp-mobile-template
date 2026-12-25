package com.yandey.kmplate.core.database

// sample:file articles (the articles tables' migration; remove-samples.sh deletes it with them)

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.fileDatabaseBuilder
import com.yandey.kmplate.core.testing.database.testDatabasePath
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * Each migration of `AppDatabase`, on a device and the iOS simulator: a database is written as the old version wrote it
 * ([createExportedSchema], from the schema Room exported for that version), then opened by the current `AppDatabase`,
 * which must migrate it without losing rows. Copy one test per version bump. The 2 → 3 and 3 → 4 tests live here too:
 * background-tasks and articles samples are removed together.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppDatabaseMigrationIntegrationTest {
    @Test
    fun version1To2_keepsTheArticles_andAddsAnEmptyPageState() = runTest {
        val path = testDatabasePath("migration_1_2.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 1)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first().map { it.id to it.title } shouldBe listOf(7L to "Starship")
            db.articleDao().pageState().shouldBeNull()
        } finally {
            db.close()
        }
    }

    @Test
    fun version2To3_keepsTheArticles() = runTest {
        val path = testDatabasePath("migration_2_3.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 2)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            execSQL("INSERT INTO article_page_state (id, next_offset, refreshed_at_millis) VALUES (0, 10, 1700000000000)")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first().map { it.id } shouldBe listOf(7L)
            db.articleDao().pageState()?.nextOffset shouldBe 10
        } finally {
            db.close()
        }
    }

    @Test
    fun version3To4_replacesTheRunLogWithAnEmptyEventLog_andAddsNoTimer() = runTest {
        val path = testDatabasePath("migration_3_4.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 3)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            execSQL("INSERT INTO task_run_log (id, task, attempt, outcome, finished_at_millis) VALUES (1, 'Flaky', 2, 'retried', 1700000000000)")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first().map { it.id } shouldBe listOf(7L)
            db.taskEventDao().observeLatest("Flaky", limit = 10).first() shouldBe emptyList()
            db.timerRunDao().observe().first().shouldBeNull()
        } finally {
            db.close()
        }
    }

    @Test
    fun version4To5_keepsTheListedArticles_asStale() = runTest {
        val path = testDatabasePath("migration_4_5.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 4)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first().map { it.id to it.position } shouldBe listOf(7L to 0)
            db.articleDao().articleById(7)?.storedAtMillis shouldBe 0
        } finally {
            db.close()
        }
    }

    @Test
    fun version5To6_addsAnEmptyQueueOfPendingWrites_andKeepsTheArticles() = runTest {
        val path = testDatabasePath("migration_5_6.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 5)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position, stored_at_millis) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0, 5)",
            )
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().articleById(7)?.storedAtMillis shouldBe 5
            db.pendingWriteDao().pending("registration.profile") shouldBe emptyList()
        } finally {
            db.close()
        }
    }

    @Test
    fun version7To8_keepsTheArticlesDates_andAcceptsAnUnknownOne() = runTest {
        val path = testDatabasePath("migration_7_8.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 7)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position, stored_at_millis) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0, 5)",
            )
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            val article = requireNotNull(db.articleDao().articleById(7))
            article.publishedAtMillis shouldBe 1_700_000_000_000
            db.articleDao().upsert(listOf(article.copy(publishedAtMillis = null)))
            db.articleDao().articleById(7)?.publishedAtMillis shouldBe null
        } finally {
            db.close()
        }
    }
}