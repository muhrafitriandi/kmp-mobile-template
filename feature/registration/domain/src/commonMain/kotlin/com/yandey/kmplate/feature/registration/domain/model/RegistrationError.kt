package com.yandey.kmplate.feature.registration.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** Why creating a profile failed. */
sealed interface RegistrationError : Error {
    /** Someone has this username: the availability check's answer while the user types. */
    data object UsernameTaken : RegistrationError

    /**
     * The backend refused the profile and named the inputs, each with its own text written for users (a `VALIDATION_ERROR`
     * envelope): the screen shows that text as it is. The field names are the API's (`details[].type`).
     */
    data class Rejected(val fieldErrors: List<DataError.Api.FieldError>) : RegistrationError

    /** The use case's own check rejected [input] with [error]: the screen let through something the rules don't accept. */
    data class InvalidInput(
        val input: ProfileInput,
        val error: Error,
    ) : RegistrationError

    data class Data(val error: DataError) : RegistrationError
}

/** The inputs a new profile has, so a domain error can name one without knowing the screen. */
enum class ProfileInput { USERNAME, EMAIL, AGE, PASSWORD, COUNTRY }