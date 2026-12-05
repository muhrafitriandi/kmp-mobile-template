package com.yandey.kmplate.feature.settings.domain.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

/** Settings stored on the device. Observing never fails: an unreadable file reads as the defaults. */
interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>

    suspend fun setThemePreference(preference: ThemePreference): EmptyResult<SettingsError>

    suspend fun setDynamicColor(enabled: Boolean): EmptyResult<SettingsError>
}