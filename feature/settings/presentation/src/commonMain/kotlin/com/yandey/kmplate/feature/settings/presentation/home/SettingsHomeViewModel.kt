package com.yandey.kmplate.feature.settings.presentation.home

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.observability.AppInfo
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetDynamicColorUseCase
import com.yandey.kmplate.feature.settings.domain.usecase.SetThemePreferenceUseCase
import com.yandey.kmplate.feature.settings.presentation.mapper.toMessage
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.KoinViewModel

/** The screen shows the stored settings, never its own copy: a change is saved first and then observed back. */
@KoinViewModel
class SettingsHomeViewModel(
    observeSettings: ObserveAppSettingsUseCase,
    private val setThemePreference: SetThemePreferenceUseCase,
    private val setDynamicColor: SetDynamicColorUseCase,
    appInfo: AppInfo,
) : MviViewModel<SettingsHomeUiState, SettingsHomeUiEvent, SettingsHomeUiEffect>(
    SettingsHomeUiState(appVersion = appInfo.version, environment = appInfo.environment),
) {
    init {
        observeSettings()
            .onEach { settings -> updateState { copy(themePreference = settings.themePreference, dynamicColor = settings.dynamicColor) } }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: SettingsHomeUiEvent) = when (event) {
        SettingsHomeUiEvent.Back -> sendEffect(SettingsHomeUiEffect.NavigateBack)
        is SettingsHomeUiEvent.ThemeSelected -> save(Setting.THEME) { setThemePreference(event.preference) }
        is SettingsHomeUiEvent.DynamicColorChanged -> save(Setting.DYNAMIC_COLOR) { setDynamicColor(event.enabled) }
    }

    // Only the newest value of a setting matters: a tap while the previous one is saving replaces it (launchLatest).
    private fun save(setting: Setting, command: suspend () -> EmptyResult<SettingsError>) {
        launchLatest(setting) { command().onFailure { sendEffect(SettingsHomeUiEffect.ShowMessage(it.toMessage())) } }
    }

    private enum class Setting { THEME, DYNAMIC_COLOR }
}