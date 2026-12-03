package com.yandey.kmplate.core.testing.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

@OptIn(ExperimentalForeignApi::class)
actual fun testDatabasePath(fileName: String): String {
    val path = NSTemporaryDirectory() + fileName
    // SQLite's side files go too, or a leftover journal would be replayed into the new database.
    listOf("", "-wal", "-shm", "-journal").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, null) }
    return path
}

actual inline fun <reified T : RoomDatabase> fileDatabaseBuilder(path: String): RoomDatabase.Builder<T> = Room.databaseBuilder<T>(name = path)