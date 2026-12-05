package com.yandey.kmplate.feature.settings.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.datastore.createDataStore
import com.yandey.kmplate.core.datastore.dataStorePath
import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.data.local.AppSettingsSerializer
import com.yandey.kmplate.feature.settings.data.local.SettingsFiles
import org.koin.core.annotation.Named
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** One DataStore per file, created once: a second instance on the same file throws. */
@Single
@Named(KoinQualifiers.APP_SETTINGS_STORE)
internal fun appSettingsDataStore(@Provided context: Context, dispatchers: AppDispatchers): DataStore<AppSettingsPreferences> =
    createDataStore(AppSettingsSerializer, dispatchers) { dataStorePath(context, SettingsFiles.APP_SETTINGS) }