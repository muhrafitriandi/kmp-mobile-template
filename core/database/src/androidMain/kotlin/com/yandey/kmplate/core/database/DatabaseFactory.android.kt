package com.yandey.kmplate.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** Android: the file in the app's private databases directory (`Context.getDatabasePath`). */
@Single
actual class DatabaseFactory(
    @Provided context: Context,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    @PublishedApi internal val context: Context = context.applicationContext

    /** Opens database [T] in the file [fileName] of the app's private databases directory. */
    actual inline fun <reified T : RoomDatabase> create(fileName: String): T =
        Room.databaseBuilder<T>(context = context, name = context.getDatabasePath(fileName).absolutePath).buildDatabase(dispatchers)
}