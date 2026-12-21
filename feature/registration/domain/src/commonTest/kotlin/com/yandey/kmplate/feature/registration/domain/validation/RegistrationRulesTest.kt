package com.yandey.kmplate.feature.registration.domain.validation

import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.testing.validation.AdversarialInputs
import com.yandey.kmplate.core.testing.validation.shouldAccept
import com.yandey.kmplate.core.testing.validation.shouldReject
import com.yandey.kmplate.core.testing.validation.shouldRejectAll
import kotlin.test.Test

class RegistrationRulesTest {
    @Test
    fun username_isNormalized_andBoundedOnBothEnds() {
        RegistrationRules.username.shouldAccept(
            "  Ada_Lovelace " to "ada_lovelace",
            "abcdefgh" to "abcdefgh", // exactly the minimum
            "a".repeat(20) to "a".repeat(20), // exactly the maximum
            "j.doe_1990" to "j.doe_1990",
        )
        RegistrationRules.username.shouldReject(
            "" to ValidationError.Required,
            "abcdefg" to ValidationError.TooShort(8),
            "a".repeat(21) to ValidationError.TooLong(20),
            "ada lovelace" to ProfileRuleError.UsernameCharacters,
            "ada-lovelace" to ProfileRuleError.UsernameCharacters,
        )
    }

    @Test
    fun username_rejectsWhatLooksEmpty_emoji_andOtherScripts() {
        RegistrationRules.username.shouldRejectAll(AdversarialInputs.blank)
        // 8 or more characters each, so only the character rule can reject them.
        RegistrationRules.username.shouldRejectAll(AdversarialInputs.emoji.map { it.repeat(8) })
        RegistrationRules.username.shouldRejectAll(AdversarialInputs.rightToLeft.map { it.repeat(8) })
        RegistrationRules.username.shouldReject("ålesund_01" to ProfileRuleError.UsernameCharacters) // a letter outside a–z
    }

    @Test
    fun email_isTrimmedAndLowercased_beforeItsFormatIsChecked() {
        RegistrationRules.email.shouldAccept(" Ada@Example.COM " to "ada@example.com")
        RegistrationRules.email.shouldReject("" to ValidationError.Required, "ada@" to ValidationError.InvalidEmail)
        RegistrationRules.email.shouldRejectAll(AdversarialInputs.blank)
    }

    @Test
    fun ageText_parses_andKeepsTheBoundsOfTheParsedAge() {
        RegistrationRules.ageText.shouldAccept(" 18 " to 18, "120" to 120)
        RegistrationRules.ageText.shouldReject(
            "" to ValidationError.Required,
            "17" to ValidationError.TooSmall(18),
            "121" to ValidationError.TooLarge(120),
            "eighteen" to ValidationError.NotANumber,
        )
        RegistrationRules.ageText.shouldRejectAll(AdversarialInputs.numbersThatOverflowOrLookLikeNumbers)
        RegistrationRules.age.shouldReject(Int.MIN_VALUE to ValidationError.TooSmall(18), Int.MAX_VALUE to ValidationError.TooLarge(120))
    }

    @Test
    fun country_isOptional_butAChosenOneMustBeListed() {
        RegistrationRules.country.shouldAccept("" to null, " " to null, " JP " to "JP")
        // Codes are exact: the picker sends them, nobody types them.
        RegistrationRules.country.shouldReject("XX" to ValidationError.NotAnOption, "jp" to ValidationError.NotAnOption)
    }

    @Test
    fun password_isNotTrimmed_andNeedsLengthAndADigit() {
        RegistrationRules.password.shouldAccept("hunter22" to "hunter22", " spaced 1 " to " spaced 1 ")
        RegistrationRules.password.shouldReject(
            "" to ValidationError.Required,
            "abc1" to ValidationError.TooShort(8),
            "password" to ProfileRuleError.PasswordNeedsDigit,
        )
        RegistrationRules.password.shouldRejectAll(AdversarialInputs.blank)
    }
}