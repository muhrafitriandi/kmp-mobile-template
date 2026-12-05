package com.yandey.kmplate.feature.settings.data.mapper

import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference

/** An unknown stored name (a removed or renamed option) reads as the default instead of corrupting the file. */
internal fun AppSettingsPreferences.toDomain(): AppSettings = AppSettings(
    themePreference = ThemePreference.entries.firstOrNull { it.name == themePreference } ?: ThemePreference.SYSTEM,
    dynamicColor = dynamicColor,
)

internal fun AppSettings.toPreferences(): AppSettingsPreferences = AppSettingsPreferences(themePreference = themePreference.name, dynamicColor = dynamicColor)