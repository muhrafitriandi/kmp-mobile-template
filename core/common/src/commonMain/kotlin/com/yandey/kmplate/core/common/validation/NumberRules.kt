package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.validation.ValidationError.NotANumber
import com.yandey.kmplate.core.common.validation.ValidationError.TooLarge
import com.yandey.kmplate.core.common.validation.ValidationError.TooSmall

/**
 * Parses an optionally signed whole number written with 0–9. A number too large for an `Int` fails with [TooLarge] (or
 * [TooSmall] when negative), never wraps around.
 */
public fun Rules.int(): Validator<String, Int, ValidationError> = Validator { input ->
    val text = input.trim()
    val value = text.takeIf { INTEGER.matches(it) }?.toIntOrNull()
    when {
        value != null -> ok(value)
        !INTEGER.matches(text) -> fail(NotANumber)
        text.startsWith('-') -> fail(TooSmall(Int.MIN_VALUE))
        else -> fail(TooLarge(Int.MAX_VALUE))
    }
}

/**
 * Parses a decimal written with 0–9 and a `.` separator. Run [Normalize.number] first for a `,` separator or grouping. No
 * exponent, `NaN` or `Infinity`. shortcut: a `Double`, fine for a measurement; for money, parse to minor units once a form needs
 * it.
 */
public fun Rules.decimal(): Validator<String, Double, ValidationError> = Validator { input ->
    val text = input.trim()
    if (!DECIMAL.matches(text)) return@Validator fail(NotANumber)
    val value = text.toDouble()
    when {
        value == Double.POSITIVE_INFINITY -> fail(TooLarge(Double.MAX_VALUE))
        value == Double.NEGATIVE_INFINITY -> fail(TooSmall(-Double.MAX_VALUE))
        else -> ok(value)
    }
}

/** At least [min] (inclusive). */
public fun <T> Rules.atLeast(min: T): Validator<T, T, TooSmall> where T : Number, T : Comparable<T> = Validator { input -> if (input < min) fail(TooSmall(min)) else ok(input) }

/** At most [max] (inclusive). */
public fun <T> Rules.atMost(max: T): Validator<T, T, TooLarge> where T : Number, T : Comparable<T> = Validator { input -> if (input > max) fail(TooLarge(max)) else ok(input) }

/** Between [min] and [max], both inclusive. */
public fun <T> Rules.between(min: T, max: T): Validator<T, T, ValidationError> where T : Number, T : Comparable<T> {
    require(min <= max) { "between needs min <= max, was min=$min max=$max" }
    return atLeast(min) then atMost(max)
}

private val INTEGER = Regex("[+-]?[0-9]+")
private val DECIMAL = Regex("""[+-]?([0-9]+(\.[0-9]*)?|\.[0-9]+)""")