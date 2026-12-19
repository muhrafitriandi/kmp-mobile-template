package com.yandey.kmplate.feature.settings.presentation.appearance

import app.cash.turbine.test
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SettingsAppearanceSourceTest {
    @Test
    fun theStoredChoice_andEveryChange_becomeTheAppearance() = runTest {
        val repository = FakeSettingsRepository(AppSettings(themePreference = ThemePreference.DARK))

        SettingsAppearanceSource(ObserveAppSettingsUseCase(repository)).appearance.test {
            awaitItem() shouldBe Appearance(themeMode = ThemeMode.DARK, dynamicColor = true)

            repository.settings.value = AppSettings(themePreference = ThemePreference.LIGHT, dynamicColor = false)

            awaitItem() shouldBe Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)
        }
    }
}