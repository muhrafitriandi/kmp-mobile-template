package com.yandey.kmplate.feature.settings.data.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.settings.data.local.AppSettingsStore
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
internal class SettingsRepositoryImpl(private val store: AppSettingsStore) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = store.settings

    override suspend fun setThemePreference(preference: ThemePreference): EmptyResult<SettingsError> = update { it.copy(themePreference = preference) }

    override suspend fun setDynamicColor(enabled: Boolean): EmptyResult<SettingsError> = update { it.copy(dynamicColor = enabled) }

    private suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<SettingsError> = store.update(transform).mapError { SettingsError.Data(it) }
}