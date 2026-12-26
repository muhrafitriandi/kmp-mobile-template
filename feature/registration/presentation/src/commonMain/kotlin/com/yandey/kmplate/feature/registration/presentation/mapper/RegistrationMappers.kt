package com.yandey.kmplate.feature.registration.presentation.mapper

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.platform.file.PickedFileError
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileInput
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.validation.ProfileRuleError
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.presentation.create.RegistrationField
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_too_large
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_unreadable
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_password_digit
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_password_mismatch
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_username_characters
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_validation_username_taken
import com.yandey.kmplate.feature.registration.presentation.model.ProfileUiModel

/**
 * The form's own messages: the feature's errors, plus a clearer text for the one `sameAs` rule (the confirmation). Null means
 * "use the shared message", which every `ValidationError` has.
 */
internal fun registrationMessage(error: Error): UiText? = when (error) {
    ProfileRuleError.UsernameCharacters -> UiText.Resource(Res.string.registration_validation_username_characters)
    ProfileRuleError.PasswordNeedsDigit -> UiText.Resource(Res.string.registration_validation_password_digit)
    RegistrationError.UsernameTaken -> UiText.Resource(Res.string.registration_validation_username_taken)
    ValidationError.MustMatch -> UiText.Resource(Res.string.registration_validation_password_mismatch)
    else -> null
}

/** Why the picked photo can't be used. */
internal fun PickedFileError.toPhotoMessage(): UiText = when (this) {
    is PickedFileError.TooLarge -> UiText.Resource(Res.string.registration_photo_too_large, RegistrationRules.PHOTO_MAX_MEGABYTES)
    PickedFileError.Unreadable -> UiText.Resource(Res.string.registration_photo_unreadable)
}

/** The form field a domain error names, so the use case's rejection lands on the right input. */
internal fun ProfileInput.toField(): RegistrationField = when (this) {
    ProfileInput.USERNAME -> RegistrationField.USERNAME
    ProfileInput.EMAIL -> RegistrationField.EMAIL
    ProfileInput.AGE -> RegistrationField.AGE
    ProfileInput.PASSWORD -> RegistrationField.PASSWORD
    ProfileInput.COUNTRY -> RegistrationField.COUNTRY
}

/** The backend's input names (`details[].type` of its error envelope), mapped onto the form's fields. */
internal object RegistrationApiFields {
    const val USERNAME: String = "username"
    const val EMAIL: String = "email"
    const val AGE: String = "age"
    const val PASSWORD: String = "password"

    /** The field an API error names, or null when it names no input of this form (then it is shown as a message). */
    fun toField(apiField: String): RegistrationField? = when (apiField) {
        USERNAME -> RegistrationField.USERNAME
        EMAIL -> RegistrationField.EMAIL
        AGE -> RegistrationField.AGE
        PASSWORD -> RegistrationField.PASSWORD
        else -> null
    }
}

internal fun Profile.toUiModel(): ProfileUiModel = ProfileUiModel(username = username, email = email, age = age, status = status)