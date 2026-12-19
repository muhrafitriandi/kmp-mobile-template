package com.yandey.kmplate.feature.settings.presentation.appearance

import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.feature.settings.presentation.mapper.toThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * The user's stored choice as the app's [Appearance] (ADR 0013): the settings sample is the one [AppearanceSource]. Its
 * store is preloaded (`appSettingsPreload`, ADR 0023), so the first value is the stored one.
 */
@Single
internal class SettingsAppearanceSource(repository: SettingsRepository) : AppearanceSource {
    override val appearance: Flow<Appearance> = repository.observeSettings().map { it.toAppearance() }
}

internal fun AppSettings.toAppearance(): Appearance = Appearance(themeMode = themePreference.toThemeMode(), dynamicColor = dynamicColor)