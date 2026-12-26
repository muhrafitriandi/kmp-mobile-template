package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.ObserveResults
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.platform.file.PickableFiles
import com.yandey.kmplate.core.platform.file.rememberFilePicker
import com.yandey.kmplate.core.presentation.form.rememberFormFocus
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.feature.registration.presentation.country.CountryPicked
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CreateProfileEntry(navigator: Navigator) {
    val viewModel = koinViewModel<CreateProfileViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = rememberFormFocus<RegistrationField>()
    val filePicker = rememberFilePicker { viewModel.onEvent(CreateProfileUiEvent.PhotoPicked(it)) }

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is CreateProfileUiEffect.Focus -> focus.focus(effect.field)
            is CreateProfileUiEffect.OpenCountryPicker -> navigator.goTo(RegistrationRoute.PickCountry(effect.selected))
            CreateProfileUiEffect.OpenPhotoPicker -> filePicker.pick(PickableFiles.Photo)
            CreateProfileUiEffect.NavigateBack -> navigator.goBack()
        }
    }
    // The picker's choice fills the country field, like typing would.
    ObserveResults(navigator, CountryPicked) { code -> viewModel.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.COUNTRY, code)) }

    CreateProfileScreen(state = state, onEvent = viewModel::onEvent, focus = focus)
}