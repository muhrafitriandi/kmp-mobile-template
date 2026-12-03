package com.yandey.kmplate.core.testing.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry

actual fun testDatabasePath(fileName: String): String {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    context.deleteDatabase(fileName)
    return context.getDatabasePath(fileName).absolutePath
}

actual inline fun <reified T : RoomDatabase> fileDatabaseBuilder(path: String): RoomDatabase.Builder<T> =
    Room.databaseBuilder<T>(context = InstrumentationRegistry.getInstrumentation().targetContext, name = path)