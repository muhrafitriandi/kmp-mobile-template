package com.yandey.kmplate.core.testing.database

import androidx.room3.RoomDatabase

/**
 * An in-memory Room database for integration tests, gone when it is closed. Finish it like production does:
 * `inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(dispatcher))`, and `close()` it in `@AfterTest`.
 * Android needs a device (`*IntegrationTest`, `connectedAndroidDeviceTest`); the host JVM has no Context.
 */
expect inline fun <reified T : RoomDatabase> inMemoryDatabaseBuilder(): RoomDatabase.Builder<T>