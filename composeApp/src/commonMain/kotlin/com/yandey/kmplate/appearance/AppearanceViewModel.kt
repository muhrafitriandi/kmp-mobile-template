package com.yandey.kmplate.appearance

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.usecase.ObserveAppSettingsUseCase
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.KoinViewModel

/** `null` until the stored settings are read, so `App()` never shows the default theme first and then switches. */
data class AppearanceUiState(val settings: AppSettings? = null)

/** The theme of the whole app, from the settings feature. It has no events: the settings screen changes the store. */
@KoinViewModel
class AppearanceViewModel(observeSettings: ObserveAppSettingsUseCase) : MviViewModel<AppearanceUiState, Nothing, Nothing>(AppearanceUiState()) {
    init {
        observeSettings().onEach { settings -> updateState { copy(settings = settings) } }.launchIn(viewModelScope)
    }

    override fun onEvent(event: Nothing) = Unit
}