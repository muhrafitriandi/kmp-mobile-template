package com.yandey.kmplate.feature.settings.data.local

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.datastore.safeDataStoreCall
import com.yandey.kmplate.feature.settings.data.mapper.toDomain
import com.yandey.kmplate.feature.settings.data.mapper.toPreferences
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single // holds the StateFlow: one instance
internal class AppSettingsStoreImpl(
    @Named(KoinQualifiers.APP_SETTINGS_STORE) private val dataStore: DataStore<AppSettingsPreferences>,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : AppSettingsStore {
    override val settings: StateFlow<AppSettings> = dataStore.data
        .map { it.toDomain() }
        .stateIn(appScope, SharingStarted.Eagerly, AppSettingsPreferences().toDomain())

    override suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<DataError.Local> =
        safeDataStoreCall { dataStore.updateData { stored -> transform(stored.toDomain()).toPreferences() } }.asEmptyResult()
}