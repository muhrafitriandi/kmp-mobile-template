package com.yandey.kmplate.feature.settings.data.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.data.local.SettingsFiles
import com.yandey.kmplate.feature.settings.data.mapper.toDomain
import com.yandey.kmplate.feature.settings.data.mapper.toPreferences
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Named

@Factory
internal class SettingsRepositoryImpl(@Named(SettingsFiles.APP_SETTINGS) private val store: KeyValueStore<AppSettingsPreferences>) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = store.data.map { it.toDomain() }.distinctUntilChanged()

    override suspend fun setThemePreference(preference: ThemePreference): EmptyResult<SettingsError> = update { it.copy(themePreference = preference) }

    override suspend fun setDynamicColor(enabled: Boolean): EmptyResult<SettingsError> = update { it.copy(dynamicColor = enabled) }

    private suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<SettingsError> =
        store.update { stored -> transform(stored.toDomain()).toPreferences() }.mapError { SettingsError.Data(it) }
}