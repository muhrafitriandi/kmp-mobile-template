package com.yandey.kmplate.feature.registration.domain.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.Normalize
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.common.validation.Validator
import com.yandey.kmplate.core.common.validation.between
import com.yandey.kmplate.core.common.validation.email
import com.yandey.kmplate.core.common.validation.int
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.common.validation.oneOf
import com.yandey.kmplate.core.common.validation.optional
import com.yandey.kmplate.core.common.validation.required
import com.yandey.kmplate.core.common.validation.rule
import com.yandey.kmplate.core.common.validation.then

/**
 * Every rule of a new profile, written once. The form validates with these values as the user types; `CreateProfileUseCase`
 * validates again with the **same** values before saving (kmp-form-validation).
 */
object RegistrationRules {
    const val USERNAME_MIN_LENGTH = 8
    const val USERNAME_MAX_LENGTH = 20
    const val MIN_AGE = 18
    const val MAX_AGE = 120
    const val PASSWORD_MIN_LENGTH = 8

    /** What the server takes; checked before anything is sent. */
    const val PHOTO_MAX_MEGABYTES = 5

    /** Trimmed and lowercased first, so `" Astronaut"` and `"astronaut"` are the same username. */
    val username: Validator<String, String, Error> = Normalize.trim() then
        Normalize.lowercase() then
        Rules.required() then
        Rules.length(min = USERNAME_MIN_LENGTH, max = USERNAME_MAX_LENGTH) then
        Rules.rule(ProfileRuleError.UsernameCharacters) { name -> name.all { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' } }

    val email: Validator<String, String, Error> = Normalize.trim() then Normalize.lowercase() then Rules.required() then Rules.email()

    /** The parsed age: what the use case checks again. */
    val age: Validator<Int, Int, ValidationError> = Rules.between(MIN_AGE, MAX_AGE)

    /** The typed age: text in, `Int` out. */
    val ageText: Validator<String, Int, ValidationError> = Normalize.trim() then Rules.required() then Rules.int() then age

    /** The countries a profile can name (ISO 3166-1 alpha-2), in the order the picker lists them. */
    val countryCodes: List<String> = listOf("ID", "MY", "SG", "US", "GB", "DE", "JP", "AU")

    /** A chosen country: what the use case checks again. */
    val countryCode: Validator<String, String, ValidationError> = Rules.oneOf(countryCodes)

    /** Optional: no country is fine, a chosen one must be in [countryCodes]. */
    val country: Validator<String, String?, ValidationError> = (Normalize.trim() then countryCode).optional()

    /** Not trimmed: spaces are allowed in a password, only an empty or blank one isn't. */
    val password: Validator<String, String, Error> = Rules.required() then
        Rules.length(min = PASSWORD_MIN_LENGTH) then
        Rules.rule(ProfileRuleError.PasswordNeedsDigit) { password -> password.any { it in '0'..'9' } }
}