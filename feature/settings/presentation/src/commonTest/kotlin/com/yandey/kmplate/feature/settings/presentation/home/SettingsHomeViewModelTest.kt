package com.yandey.kmplate.feature.settings.presentation.home

import app.cash.turbine.test
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
import com.yandey.kmplate.feature.settings.presentation.mapper.toMessage
import com.yandey.kmplate.feature.settings.presentation.model.AppearanceChoiceUiModel
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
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
    private val messages = UserMessageController()

    private fun viewModel() = SettingsHomeViewModel(
        observeSettings = ObserveAppSettingsUseCase(repository),
        setThemePreference = SetThemePreferenceUseCase(repository),
        setDynamicColor = SetDynamicColorUseCase(repository),
        appInfo = AppInfo(version = "2.0.1", environment = "qa"),
        messages = messages,
    )

    @Test
    fun theStoredSettings_andTheAppInfo_areShown() = runViewModelTest {
        viewModel().state.value shouldBe SettingsHomeUiState(
            appearance = AppearanceChoiceUiModel(themePreference = ThemePreference.LIGHT, dynamicColor = true),
            appVersion = "2.0.1",
            environment = "qa",
        )
    }

    @Test
    fun beforeTheStoreIsRead_noChoiceIsShown_insteadOfDefaultsThatJump() = runViewModelTest {
        val neverRead = object : SettingsRepository by repository {
            override fun observeSettings() = emptyFlow<AppSettings>()
        }
        val vm = SettingsHomeViewModel(
            observeSettings = ObserveAppSettingsUseCase(neverRead),
            setThemePreference = SetThemePreferenceUseCase(neverRead),
            setDynamicColor = SetDynamicColorUseCase(neverRead),
            appInfo = AppInfo(version = "2.0.1", environment = "qa"),
            messages = messages,
        )

        // Before the fix: SYSTEM and dynamic color on, then the stored LIGHT a frame later (KMP-3703).
        vm.state.value.appearance.shouldBeNull()
        vm.state.value.appVersion shouldBe "2.0.1"
    }

    @Test
    fun aChange_isSaved_andShownOnceStored() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))
        vm.onEvent(SettingsHomeUiEvent.DynamicColorChanged(false))

        repository.settings.value shouldBe AppSettings(themePreference = ThemePreference.DARK, dynamicColor = false)
        vm.state.value.appearance shouldBe AppearanceChoiceUiModel(themePreference = ThemePreference.DARK, dynamicColor = false)
    }

    @Test
    fun quickTaps_endOnTheLastChoice() = runViewModelTest {
        val vm = viewModel()

        listOf(ThemePreference.DARK, ThemePreference.SYSTEM, ThemePreference.DARK, ThemePreference.LIGHT).forEach {
            vm.onEvent(SettingsHomeUiEvent.ThemeSelected(it))
        }

        repository.settings.value.themePreference shouldBe ThemePreference.LIGHT
        vm.state.value.appearance?.themePreference shouldBe ThemePreference.LIGHT
    }

    @Test
    fun aFailedSave_showsAMessage_andKeepsTheStoredValue() = runViewModelTest {
        repository.failWith = DataError.Local.DISK_FULL
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))

        messages.current.first() shouldBe UserMessage(SettingsError.Data(DataError.Local.DISK_FULL).toMessage())
        vm.state.value.appearance?.themePreference shouldBe ThemePreference.LIGHT
    }

    @Test
    fun back_navigatesBack() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(SettingsHomeUiEvent.Back)
            effects.awaitItem() shouldBe SettingsHomeUiEffect.NavigateBack
        }
    }
}