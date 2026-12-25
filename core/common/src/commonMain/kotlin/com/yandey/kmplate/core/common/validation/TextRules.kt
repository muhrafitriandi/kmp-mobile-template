package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.validation.ValidationError.DigitsOnly
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidEmail
import com.yandey.kmplate.core.common.validation.ValidationError.InvalidFormat
import com.yandey.kmplate.core.common.validation.ValidationError.TooLong
import com.yandey.kmplate.core.common.validation.ValidationError.TooShort

/**
 * Counts the characters a user sees in the trimmed input: surrounding spaces never satisfy [min], and an emoji, a flag or a
 * letter with accents is one. The same text can be many more bytes, so a backend's own limit has to leave room. Text whose
 * characters are built from absurdly many parts (letters buried in accents) is [TooLong] too.
 */
fun Rules.length(min: Int = 0, max: Int = Int.MAX_VALUE): Validator<String, String, ValidationError> {
    require(min in 0..max) { "length needs 0 <= min <= max, was min=$min max=$max" }
    return Validator { input ->
        val text = input.trim()
        val count = text.visibleLength()
        when {
            count < min -> fail(TooShort(min))
            count > max || text.codePointCount() > max.toLong() * MAX_PARTS_PER_CHARACTER -> fail(TooLong(max))
            else -> ok(input)
        }
    }
}

/** The **whole** trimmed input must match [regex], not a part of it. */
fun Rules.matches(regex: Regex): Validator<String, String, InvalidFormat> = Validator { input -> if (regex.matches(input.trim())) ok(input) else fail(InvalidFormat) }

/**
 * Pragmatic, not RFC 5322: one `@`, something before it, a dot in the domain, and no spaces. The server is the real check (it
 * sends the mail); this only catches typos early.
 */
fun Rules.email(): Validator<String, String, InvalidEmail> = Validator { input -> if (EMAIL.matches(input.trim())) ok(input) else fail(InvalidEmail) }

/** The digits 0–9 only (no sign, no other scripts' digits). Strip a mask first with [Normalize.digits] if the field has one. */
fun Rules.digitsOnly(): Validator<String, String, DigitsOnly> = Validator { input -> if (DIGITS.matches(input.trim())) ok(input) else fail(DigitsOnly) }

/** The longest real ones, a family with skin tones or Scotland's flag, have 7 to 11. */
private const val MAX_PARTS_PER_CHARACTER = 16

private val EMAIL = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")
private val DIGITS = Regex("[0-9]+")