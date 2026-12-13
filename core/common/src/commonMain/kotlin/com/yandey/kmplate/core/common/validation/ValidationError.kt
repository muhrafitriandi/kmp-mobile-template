package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import kotlinx.datetime.LocalDate

/**
 * The errors of the generic [Rules], each carrying its limit. `core:presentation` gives each one default message in every
 * language, so a form declares only its own business errors (`UsernameTaken`). A new generic rule adds one case here, one rule
 * in [Rules] and one message, each in one place (ADR 0012).
 */
public sealed interface ValidationError : Error {
    /** Empty, whitespace-only or invisible-only text, or no choice made. */
    public data object Required : ValidationError

    /** Fewer than [min] characters (code points, after trimming). */
    public data class TooShort(val min: Int) : ValidationError

    /** More than [max] characters (code points, after trimming). */
    public data class TooLong(val max: Int) : ValidationError

    /** Didn't match the expected pattern. */
    public data object InvalidFormat : ValidationError

    public data object InvalidEmail : ValidationError

    /** Something other than the digits 0–9. */
    public data object DigitsOnly : ValidationError

    /** Not a number in the expected notation. */
    public data object NotANumber : ValidationError

    /** Below [min], or a negative number too large to hold. */
    public data class TooSmall(val min: Number) : ValidationError

    /** Above [max], or a number too large to hold. */
    public data class TooLarge(val max: Number) : ValidationError

    /** Not a date in ISO notation (`2008-02-29`). */
    public data object NotADate : ValidationError

    /** On or after [date], where it had to be before it. */
    public data class NotBefore(val date: LocalDate) : ValidationError

    /** On or before [date], where it had to be after it. */
    public data class NotAfter(val date: LocalDate) : ValidationError

    /** Born less than [minYears] years ago. */
    public data class TooYoung(val minYears: Int) : ValidationError

    /** A box that has to be checked (terms) isn't. */
    public data object NotChecked : ValidationError

    /** Not one of the allowed options. */
    public data object NotAnOption : ValidationError

    /** Differs from the value it has to repeat (a password confirmation). */
    public data object MustMatch : ValidationError
}