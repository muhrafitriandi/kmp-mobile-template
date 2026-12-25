package com.yandey.kmplate.feature.registration.presentation.create

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.UploadState
import com.yandey.kmplate.core.platform.file.PickedFile
import com.yandey.kmplate.core.presentation.form.FormState
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel

/**
 * [savedProfile] is set once the profile is created: the screen then shows the confirmation instead of the form.
 * [confirmingDiscard]: Back on an edited form asks first.
 */
internal data class CreateProfileUiState(
    val form: FormState<RegistrationField>,
    val passwordVisible: Boolean = false,
    val photo: PhotoUpload? = null,
    val savedProfile: ProfileUiModel? = null,
    val confirmingDiscard: Boolean = false,
) {
    /** Leaving would lose what was typed: an edited form not saved yet. */
    val hasUnsavedChanges: Boolean get() = savedProfile == null && (form.edited || photo != null)
}

/** The picked photo and how far it is on its way to the server. [id] is the server's name for it, once it is there. */
internal data class PhotoUpload(
    val file: LocalFile,
    val state: UploadState = UploadState.Uploading,
    val progress: Float = 0f,
    val id: String? = null,
)

internal sealed interface CreateProfileUiEvent {
    data class FieldChanged(
        val field: RegistrationField,
        val text: String,
    ) : CreateProfileUiEvent

    data class FieldBlurred(val field: RegistrationField) : CreateProfileUiEvent

    data class PasswordVisibilityChanged(val visible: Boolean) : CreateProfileUiEvent

    /** Opens the country picker; its choice comes back as a [FieldChanged] of the country. */
    data object PickCountry : CreateProfileUiEvent

    /** Everything about the photo. */
    sealed interface Photo : CreateProfileUiEvent

    /** Opens the system's photo picker; the choice comes back as [PhotoPicked]. */
    data object PickPhoto : Photo

    data class PhotoPicked(val picked: PickedFile) : Photo

    data object RetryPhoto : Photo

    data object RemovePhoto : Photo

    data object Submit : CreateProfileUiEvent

    data object CreateAnother : CreateProfileUiEvent

    /** The top bar's back button, system back and the iOS swipe: asks first while [CreateProfileUiState.hasUnsavedChanges]. */
    data object Back : CreateProfileUiEvent

    data object DiscardChanges : CreateProfileUiEvent

    data object KeepEditing : CreateProfileUiEvent
}

internal sealed interface CreateProfileUiEffect {
    /** Moves focus to the first field the user has to fix. */
    data class Focus(val field: RegistrationField) : CreateProfileUiEffect

    /** [selected] is the current choice, or null. */
    data class OpenCountryPicker(val selected: String?) : CreateProfileUiEffect

    data object OpenPhotoPicker : CreateProfileUiEffect

    data object NavigateBack : CreateProfileUiEffect
}