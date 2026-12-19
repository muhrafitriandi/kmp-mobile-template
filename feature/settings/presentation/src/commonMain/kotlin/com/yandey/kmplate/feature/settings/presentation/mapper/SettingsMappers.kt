package com.yandey.kmplate.feature.settings.presentation.mapper

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.model.AppearanceChoiceUiModel

/** The stored preference as the design system's theme mode; `App()` passes it to `AppTheme`. */
internal fun ThemePreference.toThemeMode(): ThemeMode = when (this) {
    ThemePreference.SYSTEM -> ThemeMode.SYSTEM
    ThemePreference.LIGHT -> ThemeMode.LIGHT
    ThemePreference.DARK -> ThemeMode.DARK
}

internal fun AppSettings.toAppearanceChoice(): AppearanceChoiceUiModel = AppearanceChoiceUiModel(themePreference, dynamicColor)

internal fun SettingsError.toMessage(): UiText = when (this) {
    is SettingsError.Data -> error.toMessage()
}