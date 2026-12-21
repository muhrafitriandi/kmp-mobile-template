package com.yandey.kmplate.feature.registration.presentation.country

import com.yandey.kmplate.feature.registration.domain.validation.RegistrationRules
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class CountriesTest {
    @Test
    fun everyCountryTheRulesAllow_hasAName() {
        countryNames.keys shouldBe RegistrationRules.countryCodes.toSet()
    }
}