package com.yandey.kmplate.core.testing.database

import androidx.room3.Room
import androidx.room3.RoomDatabase

actual inline fun <reified T : RoomDatabase> inMemoryDatabaseBuilder(): RoomDatabase.Builder<T> = Room.inMemoryDatabaseBuilder<T>()