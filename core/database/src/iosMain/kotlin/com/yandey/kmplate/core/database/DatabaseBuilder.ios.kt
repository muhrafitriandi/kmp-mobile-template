package com.yandey.kmplate.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase

/** The database file at [path], in the app's Documents directory (`AppDirectories`). Finish it with [buildAppDatabase]. */
public inline fun <reified T : RoomDatabase> databaseBuilder(path: String): RoomDatabase.Builder<T> = Room.databaseBuilder<T>(name = path)