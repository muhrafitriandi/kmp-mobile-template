package com.yandey.kmplate.feature.settings.presentation.model

import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

/**
 * The stored appearance choice the settings screen shows.
 *
 * @property themePreference Light, dark, or follow the system.
 * @property dynamicColor Whether the wallpaper-based colors are on.
 */
internal data class AppearanceChoiceUiModel(
    val themePreference: ThemePreference,
    val dynamicColor: Boolean,
)