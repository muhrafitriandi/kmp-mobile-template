package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.model.AppearanceChoiceUiModel

internal data class SettingsHomeUiState(
    /** The stored choice; null until the store is read, so the controls never start from defaults and jump (KMP-3703). */
    val appearance: AppearanceChoiceUiModel? = null,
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