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
 * which must migrate it. The articles are a cache that version 7 empties, so the older tests check that the database opens and
 * what else they brought. Copy one test per version bump. The 2 → 3 and 3 → 4 tests live here too:
 * background-tasks and articles samples are removed together.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppDatabaseMigrationIntegrationTest {
    @Test
    fun version1To2_opens_withAnEmptyPageState() = runTest {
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
            db.articleDao().observeAll().first() shouldBe emptyList()
            db.articleDao().pageState().shouldBeNull()
        } finally {
            db.close()
        }
    }

    @Test
    fun version2To3_opens() = runTest {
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
            db.articleDao().observeAll().first() shouldBe emptyList()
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
            db.taskEventDao().observeLatest("Flaky", limit = 10).first() shouldBe emptyList()
            db.timerRunDao().observe().first().shouldBeNull()
        } finally {
            db.close()
        }
    }

    @Test
    fun version4To5_opens() = runTest {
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
            db.articleDao().observeAll().first() shouldBe emptyList()
        } finally {
            db.close()
        }
    }

    @Test
    fun version5To6_addsAnEmptyQueueOfPendingWrites() = runTest {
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
            db.pendingWriteDao().pending("registration.profile") shouldBe emptyList()
        } finally {
            db.close()
        }
    }

    @Test
    fun version6To7_dropsTheReadableArticles_andTheirPageState_soTheyAreDownloadedAgain() = runTest {
        val path = testDatabasePath("migration_6_7.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 6)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position, stored_at_millis) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0, 5)",
            )
            execSQL("INSERT INTO article_page_state (id, next_offset, refreshed_at_millis) VALUES (0, 10, 1700000000000)")
            execSQL("INSERT INTO pending_writes (id, kind, payload, request_key, attempts) VALUES (1, 'registration.profile', 'enc1:x', 'key', 0)")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first() shouldBe emptyList()
            db.articleDao().pageState().shouldBeNull()
            db.pendingWriteDao().pending("registration.profile").map { it.payload } shouldBe listOf("enc1:x")
        } finally {
            db.close()
        }
    }
}