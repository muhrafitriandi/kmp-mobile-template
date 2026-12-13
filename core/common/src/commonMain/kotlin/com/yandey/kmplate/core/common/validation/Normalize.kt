package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Result

/**
 * Validators that never fail: they reshape text before the [Rules] read it, chained first with [then]
 * (`Normalize.trim() then Rules.length(min = 8)`). What they return is what the form submits.
 */
public object Normalize {
    /** Drops surrounding whitespace. */
    public fun trim(): Validator<String, String, Nothing> = normalizer { it.trim() }

    /** Trims, and turns every run of whitespace inside into one space: a name typed with a double space. */
    public fun collapseSpaces(): Validator<String, String, Nothing> = normalizer { it.trim().replace(WHITESPACE_RUN, " ") }

    /** Lowercases (locale-independent): an email or a username compared without case. */
    public fun lowercase(): Validator<String, String, Nothing> = normalizer { it.lowercase() }

    /** Keeps the digits 0–9 only: removes a phone or card mask (`+62 812-3456` → `628123456`). */
    public fun digits(): Validator<String, String, Nothing> = normalizer { text -> text.filter { it in '0'..'9' } }

    /**
     * Rewrites a typed number into `Rules.decimal()`'s notation: drops [groupingSeparator] and makes [decimalSeparator] a `.`.
     * Indonesian `1.234,5` is `number(decimalSeparator = ',', groupingSeparator = '.')` → `1234.5`. Pass the separators of the
     * user's locale: guessing them from the text is ambiguous (`1,234`).
     */
    public fun number(decimalSeparator: Char = '.', groupingSeparator: Char? = null): Validator<String, String, Nothing> {
        require(decimalSeparator != groupingSeparator) { "the decimal and grouping separators must differ" }
        return normalizer { text ->
            val ungrouped = if (groupingSeparator == null) text.trim() else text.trim().replace(groupingSeparator.toString(), "")
            ungrouped.replace(decimalSeparator, '.')
        }
    }

    private fun normalizer(transform: (String) -> String): Validator<String, String, Nothing> = Validator { Result.Success(transform(it)) }

    private val WHITESPACE_RUN = Regex("\\s+")
}