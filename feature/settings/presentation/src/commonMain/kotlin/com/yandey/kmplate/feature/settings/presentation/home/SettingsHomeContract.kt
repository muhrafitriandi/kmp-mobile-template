package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

internal data class SettingsHomeUiState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
    /** False where the phone has no wallpaper colors: Android before 12, and iOS. */
    val canUseDynamicColor: Boolean = false,
    /** A code of `AppLanguages.supported`, or null while the app follows the phone. */
    val language: String? = null,
    val languagesOpen: Boolean = false,
    val appVersion: String = "",
    val environment: String = "",
)

internal sealed interface SettingsHomeUiEvent {
    data object Back : SettingsHomeUiEvent

    data class ThemeSelected(val preference: ThemePreference) : SettingsHomeUiEvent

    data class DynamicColorChanged(val enabled: Boolean) : SettingsHomeUiEvent

    data object LanguageClicked : SettingsHomeUiEvent

    data object LanguagesDismissed : SettingsHomeUiEvent

    /** Null follows the phone. */
    data class LanguageSelected(val code: String?) : SettingsHomeUiEvent
}

internal sealed interface SettingsHomeUiEffect {
    data object NavigateBack : SettingsHomeUiEffect
}