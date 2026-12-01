package com.yandey.kmplate.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The database file in the app's Documents directory (backed up, kept across updates). Finish it with [buildAppDatabase]. */
inline fun <reified T : RoomDatabase> databaseBuilder(fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T> =
    Room.databaseBuilder<T>(name = documentDirectoryPath() + "/" + fileName)

@PublishedApi
@OptIn(ExperimentalForeignApi::class)
internal fun documentDirectoryPath(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(NSDocumentDirectory, NSUserDomainMask, null, true, null)
    return requireNotNull(url?.path) { "The Documents directory is not available" }
}