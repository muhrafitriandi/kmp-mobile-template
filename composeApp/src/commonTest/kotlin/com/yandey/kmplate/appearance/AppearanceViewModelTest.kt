package com.yandey.kmplate.appearance

import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun nothingIsKnown_untilTheStoreIsRead() {
        val neverRead = object : SettingsRepository by FakeSettingsRepository() {
            override fun observeSettings() = emptyFlow<AppSettings>()
        }

        AppearanceViewModel(ObserveAppSettingsUseCase(neverRead)).state.value.settings shouldBe null
    }

    @Test
    fun theStoredSettings_andEveryChange_areFollowed() {
        val repository = FakeSettingsRepository(AppSettings(themePreference = ThemePreference.DARK))
        val viewModel = AppearanceViewModel(ObserveAppSettingsUseCase(repository))
        viewModel.state.value.settings shouldBe AppSettings(themePreference = ThemePreference.DARK)

        repository.settings.value = AppSettings(themePreference = ThemePreference.LIGHT, dynamicColor = false)

        viewModel.state.value.settings shouldBe AppSettings(themePreference = ThemePreference.LIGHT, dynamicColor = false)
    }
}