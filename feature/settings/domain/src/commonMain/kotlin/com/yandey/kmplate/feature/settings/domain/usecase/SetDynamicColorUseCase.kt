package com.yandey.kmplate.feature.settings.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import org.koin.core.annotation.Factory

/** Wallpaper-based colors (Android 12+). Other platforms keep the brand colors whatever this says. */
@Factory
class SetDynamicColorUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean): EmptyResult<SettingsError> = repository.setDynamicColor(enabled)
}