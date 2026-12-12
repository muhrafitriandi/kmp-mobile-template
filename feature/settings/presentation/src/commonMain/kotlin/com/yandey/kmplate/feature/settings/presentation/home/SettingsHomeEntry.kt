package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<SettingsHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsHomeUiEffect.NavigateBack -> navigator.goBack()
        }
    }

    SettingsHomeScreen(state = state, onEvent = viewModel::onEvent)
}