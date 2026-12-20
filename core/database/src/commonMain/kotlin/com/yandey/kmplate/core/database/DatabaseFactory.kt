package com.yandey.kmplate.core.database

import androidx.room3.RoomDatabase

/**
 * Opens any Room database of the app by its file name, the same way on both platforms: in the app's database location
 * (Android: the private databases directory; iOS: Documents, from `AppDirectories`), finished by [buildDatabase] (the bundled
 * SQLite driver, queries on the IO dispatcher). `AppDatabase` is opened through it (`CoreDatabaseModule`); a second database
 * needs a reason (ADR 0026) and is bound the same way: `@Single fun cacheDatabase(factory: DatabaseFactory): CacheDatabase =
 * factory.create(DatabaseFiles.CACHE_DATABASE)`. Open each file once: bind the database as a `@Single`.
 */
expect class DatabaseFactory {
    /** Opens database [T] in the file [fileName] (such as `"app.db"`), creating the file on first use. */
    inline fun <reified T : RoomDatabase> create(fileName: String): T
}