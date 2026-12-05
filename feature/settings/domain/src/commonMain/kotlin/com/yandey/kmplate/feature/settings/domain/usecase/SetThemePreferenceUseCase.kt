package com.yandey.kmplate.feature.settings.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import org.koin.core.annotation.Factory

@Factory
class SetThemePreferenceUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(preference: ThemePreference): EmptyResult<SettingsError> = repository.setThemePreference(preference)
}