package com.yandey.kmplate.feature.settings.testing

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In memory. Set [failWith] to make every command fail, as a full disk would. */
class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    val settings = MutableStateFlow(initial)
    var failWith: DataError.Local? = null

    override fun observeSettings(): Flow<AppSettings> = settings

    override suspend fun setThemePreference(preference: ThemePreference): EmptyResult<SettingsError> = update { copy(themePreference = preference) }

    override suspend fun setDynamicColor(enabled: Boolean): EmptyResult<SettingsError> = update { copy(dynamicColor = enabled) }

    private fun update(transform: AppSettings.() -> AppSettings): EmptyResult<SettingsError> {
        failWith?.let { return Result.Failure(SettingsError.Data(it)) }
        settings.value = settings.value.transform()
        return Result.Success(Unit)
    }
}