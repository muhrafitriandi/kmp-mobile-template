package com.yandey.kmplate.feature.registration.presentation.create

import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.sameAs
import com.yandey.kmplate.core.presentation.form.ErrorDisplay
import com.yandey.kmplate.core.presentation.form.FormSchema
import com.yandey.kmplate.core.presentation.form.ValidForm
import com.yandey.kmplate.feature.registration.domain.model.NewProfile
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.domain.validation.UsernameAvailability
import com.yandey.kmplate.feature.registration.presentation.mapper.registrationMessage
import org.koin.core.annotation.Factory

internal enum class RegistrationField { USERNAME, EMAIL, AGE, COUNTRY, PASSWORD, CONFIRM_PASSWORD }

/**
 * The registration form, declared once from the domain's [RegistrationRules] (kmp-form-validation): which fields it has, the
 * rule of each, the username's async check, and the confirmation that depends on the password. Errors show once a field is
 * left ([ErrorDisplay.AfterBlur]) and on every field at the first submit.
 */
@Factory
internal class RegistrationForm(usernameAvailability: UsernameAvailability) {
    val schema = FormSchema<RegistrationField>(ErrorDisplay.AfterBlur, messages = ::registrationMessage)
    val username = schema.text(RegistrationField.USERNAME, RegistrationRules.username, async = usernameAvailability)
    val email = schema.text(RegistrationField.EMAIL, RegistrationRules.email)
    val age = schema.text(RegistrationField.AGE, RegistrationRules.ageText)

    /** Filled by the country picker (a screen result), never typed. */
    val country = schema.text(RegistrationField.COUNTRY, RegistrationRules.country)
    val password = schema.text(RegistrationField.PASSWORD, RegistrationRules.password)
    val confirmPassword = schema.crossField(RegistrationField.CONFIRM_PASSWORD, dependsOn = setOf(RegistrationField.PASSWORD)) { form ->
        Rules.sameAs(form.text(RegistrationField.PASSWORD))
    }

    /** The parsed values as the use case's input: the username and email normalized, the age an `Int`. */
    fun newProfile(values: ValidForm<RegistrationField>): NewProfile =
        NewProfile(username = values[username], email = values[email], age = values[age], password = values[password], country = values[country])
}