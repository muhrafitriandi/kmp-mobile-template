package com.yandey.kmplate.feature.settings.presentation.home

import app.cash.turbine.test
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.designsystem.theme.isDynamicColorAvailable
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.platform.FakeLanguageSetting
import com.yandey.kmplate.core.testing.storage.FakeUserData
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_done
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_failed
import com.yandey.kmplate.feature.settings.presentation.mapper.toMessage
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val language = FakeLanguageSetting(selected = AppLanguage.INDONESIAN)

    private val userData = FakeUserData()

    private fun viewModel() = SettingsHomeViewModel(
        observeSettings = ObserveAppSettingsUseCase(repository),
        setThemePreference = SetThemePreferenceUseCase(repository),
        setDynamicColor = SetDynamicColorUseCase(repository),
        appInfo = AppInfo(version = "2.0.1", environment = "qa"),
        messages = messages,
        languageSetting = language,
        userData = userData,
    )

    @Test
    fun theStoredSettings_andTheAppInfo_areShown() = runViewModelTest {
        viewModel().state.value shouldBe SettingsHomeUiState(
            themePreference = ThemePreference.LIGHT,
            dynamicColor = true,
            canUseDynamicColor = isDynamicColorAvailable,
            language = AppLanguage.INDONESIAN,
            appVersion = "2.0.1",
            environment = "qa",
        )
    }

    @Test
    fun aLanguage_isPickedFromTheList_whichCloses() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.LanguageClicked)
        vm.state.value.languagesOpen shouldBe true
        vm.onEvent(SettingsHomeUiEvent.LanguageSelected(AppLanguage.ENGLISH))

        language.selected.value shouldBe AppLanguage.ENGLISH
        vm.state.value.language shouldBe AppLanguage.ENGLISH
        vm.state.value.languagesOpen shouldBe false
    }

    @Test
    fun followingThePhoneAgain_removesTheChoice() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.LanguageSelected(null))

        language.selected.value shouldBe null
        vm.state.value.language shouldBe null
    }

    @Test
    fun theLanguageList_closesWithoutAChoice() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.LanguageClicked)
        vm.onEvent(SettingsHomeUiEvent.LanguagesDismissed)

        vm.state.value.languagesOpen shouldBe false
        language.selected.value shouldBe AppLanguage.INDONESIAN
    }

    @Test
    fun aLanguagePickedOnTheSystemsPage_isShown() = runViewModelTest {
        val vm = viewModel()

        language.selected.value = AppLanguage.ENGLISH

        vm.state.value.language shouldBe AppLanguage.ENGLISH
    }

    @Test
    fun deletingTheData_asksFirst_andThenSaysItIsDone() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.DeleteDataClicked)
        vm.state.value.confirmDeleteOpen shouldBe true
        userData.removals shouldBe 0
        vm.onEvent(SettingsHomeUiEvent.DeleteDataConfirmed)

        userData.removals shouldBe 1
        vm.state.value.confirmDeleteOpen shouldBe false
        vm.state.value.isDeleting shouldBe false
        messages.current.first() shouldBe UserMessage(UiText.Resource(Res.string.settings_delete_data_done))
    }

    @Test
    fun changingOnesMind_deletesNothing() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.DeleteDataClicked)
        vm.onEvent(SettingsHomeUiEvent.DeleteDataDismissed)

        vm.state.value.confirmDeleteOpen shouldBe false
        userData.removals shouldBe 0
    }

    @Test
    fun whenSomethingCouldNotBeDeleted_theUserIsTold() = runViewModelTest {
        userData.failure = DataError.Local.UNKNOWN
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.DeleteDataConfirmed)

        messages.current.first() shouldBe UserMessage(UiText.Resource(Res.string.settings_delete_data_failed))
        vm.state.value.isDeleting shouldBe false
    }

    @Test
    fun aChange_isSaved_andShownOnceStored() = runViewModelTest {
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))
        vm.onEvent(SettingsHomeUiEvent.DynamicColorChanged(false))

        repository.settings.value shouldBe AppSettings(themePreference = ThemePreference.DARK, dynamicColor = false)
        vm.state.value.themePreference shouldBe ThemePreference.DARK
        vm.state.value.dynamicColor shouldBe false
    }

    @Test
    fun quickTaps_endOnTheLastChoice() = runViewModelTest {
        val vm = viewModel()

        listOf(ThemePreference.DARK, ThemePreference.SYSTEM, ThemePreference.DARK, ThemePreference.LIGHT).forEach {
            vm.onEvent(SettingsHomeUiEvent.ThemeSelected(it))
        }

        repository.settings.value.themePreference shouldBe ThemePreference.LIGHT
        vm.state.value.themePreference shouldBe ThemePreference.LIGHT
    }

    @Test
    fun aFailedSave_showsAMessage_andKeepsTheStoredValue() = runViewModelTest {
        repository.failWith = DataError.Local.DISK_FULL
        val vm = viewModel()

        vm.onEvent(SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK))

        messages.current.first() shouldBe UserMessage(SettingsError.Data(DataError.Local.DISK_FULL).toMessage())
        vm.state.value.themePreference shouldBe ThemePreference.LIGHT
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