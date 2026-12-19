package com.yandey.kmplate.feature.registration.domain.validation

import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.AsyncValidator
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import org.koin.core.annotation.Factory

/** The username's async check: taken is invalid, a failed lookup is `Unavailable` (never invalid: saving checks again). */
@Factory
class UsernameAvailability(private val repository: ProfileRepository) : AsyncValidator<String, RegistrationError> {
    override suspend fun validate(input: String): AsyncValidation<RegistrationError> = repository.isUsernameAvailable(input).fold(
        onSuccess = { available -> if (available) AsyncValidation.Valid else AsyncValidation.Invalid(RegistrationError.UsernameTaken) },
        onFailure = { error -> AsyncValidation.Unavailable(error) },
    )
}