package com.yandey.kmplate.feature.settings.presentation.appearance

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsAppearanceSourceTest {
    @Test
    fun theStoredChoice_andEveryChange_becomeTheAppearance() = runTest {
        val repository = FakeSettingsRepository(AppSettings(themePreference = ThemePreference.DARK))
        val source = SettingsAppearanceSource(ObserveAppSettingsUseCase(repository), CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

        source.appearance.value shouldBe Appearance(themeMode = ThemeMode.DARK, dynamicColor = true)

        repository.settings.value = AppSettings(themePreference = ThemePreference.LIGHT, dynamicColor = false)

        source.appearance.value shouldBe Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)
    }

    @Test
    fun beforeTheStoreIsRead_theChoiceIsNotKnown_insteadOfAFreshInstallsLook() = runTest {
        val neverRead = object : SettingsRepository by FakeSettingsRepository() {
            override fun observeSettings() = emptyFlow<AppSettings>()
        }

        SettingsAppearanceSource(ObserveAppSettingsUseCase(neverRead), backgroundScope).appearance.value.shouldBeNull()
    }
}