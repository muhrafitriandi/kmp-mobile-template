package com.yandey.kmplate.feature.settings.presentation.home

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.observability.AppInfo
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsHomeViewModelTest {
    private val repository = FakeSettingsRepository(AppSettings(themePreference = ThemePreference.LIGHT))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SettingsHomeViewModel(
        observeSettings = ObserveAppSettingsUseCase(repository),
        setThemePreference = SetThemePreferenceUseCase(repository),
        setDynamicColor = SetDynamicColorUseCase(repository),
        appInfo = AppInfo(version = "2.0.1", environment = "qa"),
    )

    @Test
    fun theStoredSettings_andTheAppInfo_areShown() {
        viewModel().state.value shouldBe SettingsHomeUiState(
            themePreference = ThemePreference.LIGHT,
            dynamicColor = true,
            appVersion = "2.0.1",
            environment = "qa",
        )
    }

    @Test
    fun aChange_isSaved_andShownOnceStored() {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))
        vm.onEvent(SettingsHomeUiEvent.DynamicColorChanged(false))

        repository.settings.value shouldBe AppSettings(themePreference = ThemePreference.DARK, dynamicColor = false)
        vm.state.value.themePreference shouldBe ThemePreference.DARK
        vm.state.value.dynamicColor shouldBe false
    }

    @Test
    fun quickTaps_endOnTheLastChoice() {
        val vm = viewModel()

        listOf(ThemePreference.DARK, ThemePreference.SYSTEM, ThemePreference.DARK, ThemePreference.LIGHT).forEach {
            vm.onEvent(SettingsHomeUiEvent.ThemeSelected(it))
        }

        repository.settings.value.themePreference shouldBe ThemePreference.LIGHT
        vm.state.value.themePreference shouldBe ThemePreference.LIGHT
    }

    @Test
    fun aFailedSave_showsAMessage_andKeepsTheStoredValue() = runTest {
        repository.failWith = DataError.Local.DISK_FULL
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))
            awaitItem().shouldBeInstanceOf<SettingsHomeUiEffect.ShowMessage>()
        }
        vm.state.value.themePreference shouldBe ThemePreference.LIGHT
    }

    @Test
    fun back_navigatesBack() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(SettingsHomeUiEvent.Back)
            awaitItem() shouldBe SettingsHomeUiEffect.NavigateBack
        }
    }
}