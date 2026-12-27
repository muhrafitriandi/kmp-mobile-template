package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.common.storage.UserData
import com.yandey.kmplate.core.designsystem.theme.isDynamicColorAvailable
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_done
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_failed
import com.yandey.kmplate.feature.settings.presentation.mapper.toMessage
import org.koin.core.annotation.KoinViewModel

/** The screen shows the stored settings, never its own copy: a change is saved first and then observed back. */
@KoinViewModel
internal class SettingsHomeViewModel(
    observeSettings: ObserveAppSettingsUseCase,
    private val setThemePreference: SetThemePreferenceUseCase,
    private val setDynamicColor: SetDynamicColorUseCase,
    appInfo: AppInfo,
    private val messages: UserMessageController,
    private val languageSetting: LanguageSetting,
    private val userData: UserData,
) : MviViewModel<SettingsHomeUiState, SettingsHomeUiEvent, SettingsHomeUiEffect>(
    SettingsHomeUiState(
        canUseDynamicColor = isDynamicColorAvailable,
        language = languageSetting.selected.value,
        appVersion = appInfo.version,
        environment = appInfo.environment,
    ),
) {
    init {
        collectIntoState(observeSettings()) { copy(themePreference = it.themePreference, dynamicColor = it.dynamicColor) }
        collectIntoState(languageSetting.selected) { copy(language = it) }
    }

    override fun onEvent(event: SettingsHomeUiEvent) = when (event) {
        SettingsHomeUiEvent.Back -> sendEffect(SettingsHomeUiEffect.NavigateBack)
        is SettingsHomeUiEvent.ThemeSelected -> save(Setting.THEME) { setThemePreference(event.preference) }
        is SettingsHomeUiEvent.DynamicColorChanged -> save(Setting.DYNAMIC_COLOR) { setDynamicColor(event.enabled) }
        SettingsHomeUiEvent.LanguageClicked -> updateState { copy(languagesOpen = true) }
        SettingsHomeUiEvent.LanguagesDismissed -> updateState { copy(languagesOpen = false) }
        is SettingsHomeUiEvent.LanguageSelected -> selectLanguage(event.language)
        SettingsHomeUiEvent.DeleteDataClicked -> updateState { copy(confirmDeleteOpen = true) }
        SettingsHomeUiEvent.DeleteDataDismissed -> updateState { copy(confirmDeleteOpen = false) }
        SettingsHomeUiEvent.DeleteDataConfirmed -> deleteData()
    }

    private fun selectLanguage(language: AppLanguage?) {
        updateState { copy(languagesOpen = false) }
        languageSetting.select(language)
    }

    private fun deleteData() {
        updateState { copy(confirmDeleteOpen = false) }
        launchSingle(SettingsHomeUiEvent.DeleteDataConfirmed, busy = { copy(isDeleting = it) }) {
            val message = userData.removeAll().fold(onSuccess = { Res.string.settings_delete_data_done }, onFailure = { Res.string.settings_delete_data_failed })
            messages.post(UiText.Resource(message))
        }
    }

    // Only the newest value of a setting matters: a tap while the previous one is saving replaces it (launchLatest).
    private fun save(setting: Setting, command: suspend () -> EmptyResult<SettingsError>) {
        launchLatest(setting) { command().onFailure { messages.post(it.toMessage()) } }
    }

    private enum class Setting { THEME, DYNAMIC_COLOR }
}