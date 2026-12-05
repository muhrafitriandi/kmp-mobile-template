package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

data class SettingsHomeUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    val appVersion: String = "",
    val environment: String = "",
)

sealed interface SettingsHomeUiEvent {
    data object Back : SettingsHomeUiEvent

    data class ThemeSelected(val preference: ThemePreference) : SettingsHomeUiEvent

    data class DynamicColorChanged(val enabled: Boolean) : SettingsHomeUiEvent
}

sealed interface SettingsHomeUiEffect {
    data object NavigateBack : SettingsHomeUiEffect

    data class ShowMessage(val message: UiText) : SettingsHomeUiEffect
}