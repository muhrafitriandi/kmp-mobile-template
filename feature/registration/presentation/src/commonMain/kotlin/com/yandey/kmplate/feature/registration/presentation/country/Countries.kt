package com.yandey.kmplate.feature.registration.presentation.country

import com.yandey.kmplate.core.navigation.ResultKey
import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_au
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_de
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_gb
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_id
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_jp
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_my
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_sg
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_country_us
import org.jetbrains.compose.resources.StringResource

/** What the country picker sends back to the form: a code from [RegistrationRules.countryCodes], or "" for none. */
internal val CountryPicked = ResultKey<String>("registration.country")

/** The name shown for each of [RegistrationRules.countryCodes]. */
internal val countryNames: Map<String, StringResource> = mapOf(
    "ID" to Res.string.registration_country_id,
    "MY" to Res.string.registration_country_my,
    "SG" to Res.string.registration_country_sg,
    "US" to Res.string.registration_country_us,
    "GB" to Res.string.registration_country_gb,
    "DE" to Res.string.registration_country_de,
    "JP" to Res.string.registration_country_jp,
    "AU" to Res.string.registration_country_au,
)