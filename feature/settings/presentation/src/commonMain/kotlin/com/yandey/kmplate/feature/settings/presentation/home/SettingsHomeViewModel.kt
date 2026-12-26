package com.yandey.kmplate.feature.settings.presentation.home

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.designsystem.theme.isDynamicColorAvailable
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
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
    private val language: LanguageSetting,
) : MviViewModel<SettingsHomeUiState, SettingsHomeUiEvent, SettingsHomeUiEffect>(
    SettingsHomeUiState(
        canUseDynamicColor = isDynamicColorAvailable,
        language = language.selected.value,
        appVersion = appInfo.version,
        environment = appInfo.environment,
    ),
) {
    init {
        collectIntoState(observeSettings()) { copy(themePreference = it.themePreference, dynamicColor = it.dynamicColor) }
        collectIntoState(language.selected) { copy(language = it) }
    }

    override fun onEvent(event: SettingsHomeUiEvent) = when (event) {
        SettingsHomeUiEvent.Back -> sendEffect(SettingsHomeUiEffect.NavigateBack)
        is SettingsHomeUiEvent.ThemeSelected -> save(Setting.THEME) { setThemePreference(event.preference) }
        is SettingsHomeUiEvent.DynamicColorChanged -> save(Setting.DYNAMIC_COLOR) { setDynamicColor(event.enabled) }
        SettingsHomeUiEvent.LanguageClicked -> updateState { copy(languagesOpen = true) }
        SettingsHomeUiEvent.LanguagesDismissed -> updateState { copy(languagesOpen = false) }
        is SettingsHomeUiEvent.LanguageSelected -> selectLanguage(event.code)
    }

    private fun selectLanguage(code: String?) {
        // Closed first: Android starts the screen again in the new language, and the list must not come back with it.
        updateState { copy(languagesOpen = false) }
        language.select(code)
    }

    // Only the newest value of a setting matters: a tap while the previous one is saving replaces it (launchLatest).
    private fun save(setting: Setting, command: suspend () -> EmptyResult<SettingsError>) {
        launchLatest(setting) { command().onFailure { messages.post(it.toMessage()) } }
    }

    private enum class Setting { THEME, DYNAMIC_COLOR }
}