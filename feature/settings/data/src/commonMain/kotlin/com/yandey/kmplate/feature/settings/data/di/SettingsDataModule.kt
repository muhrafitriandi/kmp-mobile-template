package com.yandey.kmplate.feature.settings.data.di

import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.data.local.AppSettingsSerializer
import com.yandey.kmplate.feature.settings.data.local.SettingsFiles
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Module
@ComponentScan("com.yandey.kmplate.feature.settings.data")
@Configuration
class SettingsDataModule {
    /** One store per file, created once. Named by its file: Koin keys a binding by class, without `<…>`. */
    @Single
    @Named(SettingsFiles.APP_SETTINGS)
    internal fun appSettingsStore(factory: KeyValueStoreFactory): KeyValueStore<AppSettingsPreferences> = factory.create(SettingsFiles.APP_SETTINGS, AppSettingsSerializer)
}