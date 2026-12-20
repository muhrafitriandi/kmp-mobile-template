package com.yandey.kmplate.feature.settings.data.local

import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.datastore.PreloadedKeyValueStore
import org.koin.core.annotation.Single

/**
 * The app settings file: its own class, so Koin tells it from every other store without a name. Created once. The theme
 * and wallpaper colors are on the first frame, so it is preloaded (ADR 0023) and bound as a [Preload]: Koin binds only
 * the interfaces a class names, not the ones they extend.
 */
@Single(binds = [Preload::class])
internal class AppSettingsStore(factory: KeyValueStoreFactory) :
    PreloadedKeyValueStore<AppSettingsPreferences> by factory.createPreloaded(SettingsFiles.APP_SETTINGS, AppSettingsSerializer)