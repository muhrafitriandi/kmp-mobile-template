package com.yandey.kmplate.core.database.di

import android.content.Context
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildAppDatabase
import com.yandey.kmplate.core.database.databaseBuilder
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's database, in the app's private databases directory. */
@Single
public fun appDatabase(@Provided context: Context, dispatchers: AppDispatchers): AppDatabase = databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)