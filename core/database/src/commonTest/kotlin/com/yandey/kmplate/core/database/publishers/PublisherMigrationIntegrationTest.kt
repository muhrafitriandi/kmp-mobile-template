package com.yandey.kmplate.core.database.publishers

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildDatabase
import com.yandey.kmplate.core.database.createExportedSchema
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.database.fileDatabaseBuilder
import com.yandey.kmplate.core.testing.database.testDatabasePath
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * `AppDatabase` 6 → 7 adds `publisher`, on a device and the iOS simulator: a database written as version 6
 * (from the schema Room exported) opens with the current `AppDatabase`. Add rows of the older tables to check they survive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PublisherMigrationIntegrationTest {
    @Test
    fun version6To7_addsAnEmptyPublisherTable() = runTest {
        val path = testDatabasePath("app_migration_6_7.db")
        BundledSQLiteDriver().open(path).run {
            createExportedSchema<AppDatabase>(version = 6)
            close()
        }

        val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            db.publisherDao().observeAll().first() shouldBe emptyList()
        } finally {
            db.close()
        }
    }
}