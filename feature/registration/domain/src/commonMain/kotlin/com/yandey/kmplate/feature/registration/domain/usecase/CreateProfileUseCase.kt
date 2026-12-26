package com.yandey.kmplate.feature.registration.domain.usecase

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.validation.Validator
import com.yandey.kmplate.feature.registration.domain.model.NewProfile
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileInput
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import org.koin.core.annotation.Factory

/**
 * Validates [NewProfile] again with the same [RegistrationRules] the form used (the form is for the user's sake; this is the
 * guarantee), then saves it. The first failing input wins.
 */
@Factory
class CreateProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(profile: NewProfile): Result<Profile, RegistrationError> = validate(profile).flatMap { valid -> repository.save(valid) }

    private fun validate(profile: NewProfile): Result<Profile, RegistrationError> =
        validated(ProfileInput.USERNAME, RegistrationRules.username, profile.username).flatMap { username ->
            validated(ProfileInput.EMAIL, RegistrationRules.email, profile.email).flatMap { email ->
                validated(ProfileInput.AGE, RegistrationRules.age, profile.age).flatMap { age ->
                    validated(ProfileInput.PASSWORD, RegistrationRules.password, profile.password).flatMap { validCountry(profile.country) }.map { country ->
                        Profile(username, email, age, ProfileStatus.Pending, country, profile.photoId)
                    }
                }
            }
        }

    /** The country is optional: only a chosen one is checked. */
    private fun validCountry(country: String?): Result<String?, RegistrationError> =
        country?.let { validated(ProfileInput.COUNTRY, RegistrationRules.countryCode, it) } ?: Result.Success(null)

    private fun <I, O> validated(
        input: ProfileInput,
        rule: Validator<I, O, Error>,
        value: I,
    ): Result<O, RegistrationError> = rule.validate(value).mapError { RegistrationError.InvalidInput(input, it) }
}