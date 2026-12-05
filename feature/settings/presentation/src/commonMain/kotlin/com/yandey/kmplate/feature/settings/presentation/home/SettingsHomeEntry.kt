package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.presentation.text.asStringAsync
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<SettingsHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsHomeUiEffect.NavigateBack -> navigator.goBack()
            is SettingsHomeUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message.asStringAsync())
        }
    }

    SettingsHomeScreen(state = state, onEvent = viewModel::onEvent, snackbarHostState = snackbarHostState)
}