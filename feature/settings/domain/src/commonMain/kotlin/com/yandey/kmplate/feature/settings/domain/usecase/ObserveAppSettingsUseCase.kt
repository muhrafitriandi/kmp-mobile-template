package com.yandey.kmplate.feature.settings.domain.usecase

import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

/** The settings, and every change to them: the app theme and the settings screen both follow it. */
@Factory
class ObserveAppSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.observeSettings()
}