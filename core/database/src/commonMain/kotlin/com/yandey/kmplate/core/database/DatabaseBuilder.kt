package com.yandey.kmplate.core.database

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.yandey.kmplate.core.common.coroutines.AppDispatchers

/**
 * Finishes a Room builder the same way for every database and in tests: the bundled SQLite driver (same SQLite version
 * everywhere) and queries on the IO dispatcher. Production builders come from [DatabaseFactory]; tests finish
 * `inMemoryDatabaseBuilder` / `fileDatabaseBuilder` (`core:testing`) with it.
 */
fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildDatabase(dispatchers: AppDispatchers): T = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(dispatchers.io)
    .build()

/** Database file names, one per database: each is opened once, by its `@Single` binding. */
object DatabaseFiles {
    /** The file of [AppDatabase]. */
    const val APP_DATABASE: String = "app.db"
}