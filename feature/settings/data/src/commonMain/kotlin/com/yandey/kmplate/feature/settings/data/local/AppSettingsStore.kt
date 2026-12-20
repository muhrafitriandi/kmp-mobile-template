package com.yandey.kmplate.feature.settings.data.local

import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.datastore.preload
import org.koin.core.annotation.Single

/** The app settings file: its own class, so Koin tells it from every other store without a name. Created once. */
@Single
internal class AppSettingsStore(factory: KeyValueStoreFactory) : KeyValueStore<AppSettingsPreferences> by factory.create(SettingsFiles.APP_SETTINGS, AppSettingsSerializer)

/** The theme and wallpaper colors are on the first frame, so this file is read before it (ADR 0023). */
@Single
internal class AppSettingsPreload(store: AppSettingsStore) : Preload by store.preload(SettingsFiles.APP_SETTINGS)