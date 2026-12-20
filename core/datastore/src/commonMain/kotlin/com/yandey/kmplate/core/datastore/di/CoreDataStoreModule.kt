package com.yandey.kmplate.core.datastore.di

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

/** [com.yandey.kmplate.core.datastore.KeyValueStoreFactory]; each feature declares its own store classes on it. */
@Module
@ComponentScan("com.yandey.kmplate.core.datastore")
@Configuration
class CoreDataStoreModule