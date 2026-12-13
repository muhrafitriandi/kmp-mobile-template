package com.yandey.kmplate.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

/** The database file in the app's private database directory. Finish it with [buildAppDatabase]. */
public inline fun <reified T : RoomDatabase> databaseBuilder(context: Context, fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T> {
    val appContext = context.applicationContext
    return Room.databaseBuilder<T>(context = appContext, name = appContext.getDatabasePath(fileName).absolutePath)
}