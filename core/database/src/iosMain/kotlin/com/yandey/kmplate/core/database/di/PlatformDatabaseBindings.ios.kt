package com.yandey.kmplate.core.database.di

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildAppDatabase
import com.yandey.kmplate.core.database.databaseBuilder
import org.koin.core.annotation.Single

@Single
fun appDatabase(dispatchers: AppDispatchers): AppDatabase = databaseBuilder<AppDatabase>().buildAppDatabase(dispatchers)