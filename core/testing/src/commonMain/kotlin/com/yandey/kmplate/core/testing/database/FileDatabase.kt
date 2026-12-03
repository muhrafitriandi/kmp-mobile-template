package com.yandey.kmplate.core.testing.database

import androidx.room3.RoomDatabase

/**
 * A fresh path for a file-backed test database (any old file is deleted), for tests that must reopen a database, like
 * migration tests. Device and iOS simulator only (`*IntegrationTest`).
 */
expect fun testDatabasePath(fileName: String): String

/** A Room builder on the file at [path] (from [testDatabasePath]); finish it with `buildAppDatabase` and `close()` it. */
expect inline fun <reified T : RoomDatabase> fileDatabaseBuilder(path: String): RoomDatabase.Builder<T>