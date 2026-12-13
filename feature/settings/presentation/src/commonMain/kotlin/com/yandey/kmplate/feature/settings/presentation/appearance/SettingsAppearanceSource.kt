package com.yandey.kmplate.feature.settings.presentation.appearance

import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.presentation.mapper.toThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * The user's stored choice as the app's [Appearance] (ADR 0013): the settings sample is the one [AppearanceSource]. Until
 * the store is read, a fresh install's defaults, which follow the system.
 */
@Single
internal class SettingsAppearanceSource(
    observeSettings: ObserveAppSettingsUseCase,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : AppearanceSource {
    override val appearance: StateFlow<Appearance> =
        observeSettings().map { it.toAppearance() }.stateIn(appScope, SharingStarted.Eagerly, AppSettings().toAppearance())
}

internal fun AppSettings.toAppearance(): Appearance = Appearance(themeMode = themePreference.toThemeMode(), dynamicColor = dynamicColor)