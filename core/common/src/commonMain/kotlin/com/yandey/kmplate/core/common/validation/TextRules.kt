package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.validation.ValidationError.DigitsOnly
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidEmail
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidFormat
import com.yandey.kmplate.core.common.validation.ValidationError.TooLong
import com.yandey.kmplate.core.common.validation.ValidationError.TooShort

/**
 * Counts code points of the trimmed input: surrounding spaces never satisfy [min], and an emoji counts as one, not two UTF-16
 * chars. shortcut: a multi-code-point grapheme (a flag, a ZWJ family emoji) still counts as several; it needs a grapheme
 * breaker if a form ever cares.
 */
public fun Rules.length(min: Int = 0, max: Int = Int.MAX_VALUE): Validator<String, String, ValidationError> {
    require(min in 0..max) { "length needs 0 <= min <= max, was min=$min max=$max" }
    return Validator { input ->
        val count = input.trim().codePointCount()
        when {
            count < min -> fail(TooShort(min))
            count > max -> fail(TooLong(max))
            else -> ok(input)
        }
    }
}

/** The **whole** trimmed input must match [regex], not a part of it. */
public fun Rules.matches(regex: Regex): Validator<String, String, InvalidFormat> = Validator { input -> if (regex.matches(input.trim())) ok(input) else fail(InvalidFormat) }

/**
 * Pragmatic, not RFC 5322: one `@`, something before it, a dot in the domain, and no spaces. The server is the real check (it
 * sends the mail); this only catches typos early.
 */
public fun Rules.email(): Validator<String, String, InvalidEmail> = Validator { input -> if (EMAIL.matches(input.trim())) ok(input) else fail(InvalidEmail) }

/** The digits 0–9 only (no sign, no other scripts' digits). Strip a mask first with [Normalize.digits] if the field has one. */
public fun Rules.digitsOnly(): Validator<String, String, DigitsOnly> = Validator { input -> if (DIGITS.matches(input.trim())) ok(input) else fail(DigitsOnly) }

private val EMAIL = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")
private val DIGITS = Regex("[0-9]+")