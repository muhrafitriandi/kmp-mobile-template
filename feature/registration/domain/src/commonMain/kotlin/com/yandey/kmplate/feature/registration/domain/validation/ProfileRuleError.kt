package com.yandey.kmplate.feature.registration.domain.validation

import com.yandey.kmplate.core.common.result.Error

/** The registration rules' own errors; the generic ones are `ValidationError`, which already have messages. */
sealed interface ProfileRuleError : Error {
    /** Something other than a–z, 0–9, `_` and `.`. */
    data object UsernameCharacters : ProfileRuleError

    data object PasswordNeedsDigit : ProfileRuleError
}