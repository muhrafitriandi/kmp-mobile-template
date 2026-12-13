package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.form.rememberFormFocus
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CreateProfileEntry(navigator: Navigator) {
    val viewModel = koinViewModel<CreateProfileViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = rememberFormFocus<RegistrationField>()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is CreateProfileUiEffect.Focus -> focus.focus(effect.field)
            CreateProfileUiEffect.NavigateBack -> navigator.goBack()
        }
    }

    CreateProfileScreen(state = state, onEvent = viewModel::onEvent, focus = focus)
}