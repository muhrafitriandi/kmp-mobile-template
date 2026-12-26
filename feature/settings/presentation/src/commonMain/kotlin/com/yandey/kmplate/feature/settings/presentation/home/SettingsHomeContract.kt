package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

internal data class SettingsHomeUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    /** False where the phone has no wallpaper colors: Android before 12, and iOS. */
    val canUseDynamicColor: Boolean = false,
    /** False where the system has no page for it: the app then follows the phone. */
    val canChangeLanguage: Boolean = false,
    val appVersion: String = "",
    val environment: String = "",
)

internal sealed interface SettingsHomeUiEvent {
    data object Back : SettingsHomeUiEvent

    data class ThemeSelected(val preference: ThemePreference) : SettingsHomeUiEvent

    data class DynamicColorChanged(val enabled: Boolean) : SettingsHomeUiEvent

    data object ChangeLanguage : SettingsHomeUiEvent
}

internal sealed interface SettingsHomeUiEffect {
    data object NavigateBack : SettingsHomeUiEffect
}