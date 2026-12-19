package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

internal data class SettingsHomeUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    val appVersion: String = "",
    val environment: String = "",
)

internal sealed interface SettingsHomeUiEvent {
    data object Back : SettingsHomeUiEvent

    data class ThemeSelected(val preference: ThemePreference) : SettingsHomeUiEvent

    data class DynamicColorChanged(val enabled: Boolean) : SettingsHomeUiEvent
}

internal sealed interface SettingsHomeUiEffect {
    data object NavigateBack : SettingsHomeUiEffect
}