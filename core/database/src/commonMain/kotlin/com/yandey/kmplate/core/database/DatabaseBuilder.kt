package com.yandey.kmplate.core.database

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.yandey.kmplate.core.common.coroutines.AppDispatchers

/**
 * Finishes a platform builder ([databaseBuilder] in androidMain / iosMain) the same way on both platforms: the bundled SQLite
 * driver (same SQLite version everywhere) and queries on the IO dispatcher. Production: `AppDatabase` in `di/PlatformDatabaseBindings`.
 */
public fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildAppDatabase(dispatchers: AppDispatchers): T = setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(dispatchers.io)
    .build()

/** Database file names. */
public object DatabaseFiles {
    /** The file of [AppDatabase]. */
    public const val APP_DATABASE: String = "app.db"
}