package com.yandey.kmplate.core.database.di

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.DatabaseFiles
import com.yandey.kmplate.core.database.buildAppDatabase
import com.yandey.kmplate.core.database.databaseBuilder
import org.koin.core.annotation.Single

/** Documents, from the app's [AppDirectories] (backed up, kept across updates). */
@Single
public fun appDatabase(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
    databaseBuilder<AppDatabase>(directories.file(DatabaseFiles.APP_DATABASE)).buildAppDatabase(dispatchers)