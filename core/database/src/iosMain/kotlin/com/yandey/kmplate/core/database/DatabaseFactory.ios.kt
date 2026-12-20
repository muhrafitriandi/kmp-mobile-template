package com.yandey.kmplate.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.storage.AppDirectories
import org.koin.core.annotation.Single

/** iOS: the file in Documents, from the app's [AppDirectories] (backed up, kept across updates). */
@Single
actual class DatabaseFactory(
    @PublishedApi internal val directories: AppDirectories,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    /** Opens database [T] in the file [fileName] in Documents. */
    actual inline fun <reified T : RoomDatabase> create(fileName: String): T = Room.databaseBuilder<T>(name = directories.file(fileName)).buildDatabase(dispatchers)
}