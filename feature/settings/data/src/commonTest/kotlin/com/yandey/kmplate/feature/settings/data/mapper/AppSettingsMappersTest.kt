package com.yandey.kmplate.feature.settings.data.mapper

import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AppSettingsMappersTest {
    @Test
    fun everySetting_survivesARoundTrip() {
        ThemePreference.entries.forEach { preference ->
            listOf(true, false).forEach { dynamicColor ->
                val settings = AppSettings(themePreference = preference, dynamicColor = dynamicColor)
                settings.toPreferences().toDomain() shouldBe settings
            }
        }
    }

    @Test
    fun anUnknownOrRenamedTheme_readsAsTheDefault() {
        listOf("SEPIA", "dark", "", "SYSTEM ").forEach { stored ->
            AppSettingsPreferences(themePreference = stored).toDomain().themePreference shouldBe ThemePreference.SYSTEM
        }
    }

    @Test
    fun theStoredDefaults_areTheDomainDefaults() {
        AppSettingsPreferences().toDomain() shouldBe AppSettings()
    }
}