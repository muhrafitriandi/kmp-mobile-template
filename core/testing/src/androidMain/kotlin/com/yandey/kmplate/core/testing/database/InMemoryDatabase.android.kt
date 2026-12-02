package com.yandey.kmplate.core.testing.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry

actual inline fun <reified T : RoomDatabase> inMemoryDatabaseBuilder(): RoomDatabase.Builder<T> =
    Room.inMemoryDatabaseBuilder<T>(InstrumentationRegistry.getInstrumentation().targetContext)