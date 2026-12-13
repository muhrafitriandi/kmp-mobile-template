package com.yandey.kmplate.feature.registration.presentation.create

import com.yandey.kmplate.core.presentation.form.FormState
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel

/** [savedProfile] is set once the profile is created: the screen then shows the confirmation instead of the form. */
internal data class CreateProfileUiState(
    val form: FormState<RegistrationField>,
    val passwordVisible: Boolean = false,
    val savedProfile: ProfileUiModel? = null,
)

internal sealed interface CreateProfileUiEvent {
    data class FieldChanged(
        val field: RegistrationField,
        val text: String,
    ) : CreateProfileUiEvent

    data class FieldBlurred(val field: RegistrationField) : CreateProfileUiEvent

    data class PasswordVisibilityChanged(val visible: Boolean) : CreateProfileUiEvent

    data object Submit : CreateProfileUiEvent

    data object CreateAnother : CreateProfileUiEvent

    data object Back : CreateProfileUiEvent
}

internal sealed interface CreateProfileUiEffect {
    /** Moves focus to the first field the user has to fix. */
    data class Focus(val field: RegistrationField) : CreateProfileUiEffect

    data object NavigateBack : CreateProfileUiEffect
}