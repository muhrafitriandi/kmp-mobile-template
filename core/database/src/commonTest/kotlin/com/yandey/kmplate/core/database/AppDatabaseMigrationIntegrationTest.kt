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
 * Each migration of `AppDatabase`, on a device and the iOS simulator: a database is written as the old version would have
 * written it ([SchemaV1], checked against the exported `1.json` by `ExportedSchemaTest`), then opened by the current
 * `AppDatabase`, which must migrate it without losing rows. Copy one test per version bump. The 2 → 3 and 3 → 4 tests
 * live here too: background-tasks and articles samples are removed together.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppDatabaseMigrationIntegrationTest {
    @Test
    fun version1To2_keepsTheArticles_andAddsAnEmptyPageState() = runTest {
        val path = testDatabasePath("migration_1_2.db")
        BundledSQLiteDriver().open(path).run {
            execSQL(SchemaV1.CREATE_ARTICLES)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            execSQL("PRAGMA user_version = 1")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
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
            execSQL(SchemaV1.CREATE_ARTICLES)
            execSQL(SchemaV2.CREATE_ARTICLE_PAGE_STATE)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            execSQL("INSERT INTO article_page_state (id, next_offset, refreshed_at_millis) VALUES (0, 10, 1700000000000)")
            execSQL("PRAGMA user_version = 2")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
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
            execSQL(SchemaV1.CREATE_ARTICLES)
            execSQL(SchemaV2.CREATE_ARTICLE_PAGE_STATE)
            execSQL(SchemaV3.CREATE_TASK_RUN_LOG)
            execSQL(
                "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                    "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
            )
            execSQL("INSERT INTO task_run_log (id, task, attempt, outcome, finished_at_millis) VALUES (1, 'Flaky', 2, 'retried', 1700000000000)")
            execSQL("PRAGMA user_version = 3")
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.articleDao().observeAll().first().map { it.id } shouldBe listOf(7L)
            db.taskEventDao().observeLatest("Flaky", limit = 10).first() shouldBe emptyList()
            db.timerRunDao().observe().first().shouldBeNull()
        } finally {
            db.close()
        }
    }
}

/** The v1 schema as `1.json` exports it (Room's `${TABLE_NAME}` placeholder filled in). */
internal object SchemaV1 {
    const val CREATE_ARTICLES = "CREATE TABLE IF NOT EXISTS `articles` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
        "`summary` TEXT NOT NULL, `image_url` TEXT, `site_name` TEXT NOT NULL, `url` TEXT NOT NULL, " +
        "`published_at_millis` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))"
}

/** The table v2 added, as `2.json` exports it. */
internal object SchemaV2 {
    const val CREATE_ARTICLE_PAGE_STATE = "CREATE TABLE IF NOT EXISTS `article_page_state` (`id` INTEGER NOT NULL, " +
        "`next_offset` INTEGER, `refreshed_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
}

/** The table v3 added, as `3.json` exports it. */
internal object SchemaV3 {
    const val CREATE_TASK_RUN_LOG = "CREATE TABLE IF NOT EXISTS `task_run_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`task` TEXT NOT NULL, `attempt` INTEGER NOT NULL, `outcome` TEXT NOT NULL, `finished_at_millis` INTEGER NOT NULL)"
}