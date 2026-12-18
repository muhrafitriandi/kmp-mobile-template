package com.yandey.kmplate.feature.backgroundtasks.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun BackgroundTasksHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<BackgroundTasksHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            BackgroundTasksHomeUiEffect.NavigateBack -> navigator.goBack()
        }
    }

    BackgroundTasksHomeScreen(state = state, onEvent = viewModel::onEvent)
}