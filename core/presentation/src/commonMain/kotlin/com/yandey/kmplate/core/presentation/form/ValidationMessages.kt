package com.yandey.kmplate.core.presentation.form

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.AllFailed
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_digits_only
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid_email
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_invalid_format
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_must_match
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_a_date
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_a_number
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_after
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_an_option
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_before
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_not_checked
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_required
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_large
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_long
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_short
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_small
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_too_young
import com.yandey.kmplate.core.presentation.generated.resources.common_validation_unavailable
import com.yandey.kmplate.core.presentation.text.UiText
import org.jetbrains.compose.resources.StringResource

/** The one default message of each generic rule's error, in every language (ADR 0012). A form overrides it in its `FormSchema`. */
public fun ValidationError.toUiText(): UiText = plainMessage()?.let { UiText.Resource(it) } ?: limitMessage()

/** Exhaustive on purpose: a new `ValidationError` doesn't compile until it is listed here, as plain text or as one with a limit. */
private fun ValidationError.plainMessage(): StringResource? = when (this) {
    ValidationError.Required -> Res.string.common_validation_required

    ValidationError.InvalidFormat -> Res.string.common_validation_invalid_format

    ValidationError.InvalidEmail -> Res.string.common_validation_invalid_email

    ValidationError.DigitsOnly -> Res.string.common_validation_digits_only

    ValidationError.NotANumber -> Res.string.common_validation_not_a_number

    ValidationError.NotADate -> Res.string.common_validation_not_a_date

    ValidationError.NotChecked -> Res.string.common_validation_not_checked

    ValidationError.NotAnOption -> Res.string.common_validation_not_an_option

    ValidationError.MustMatch -> Res.string.common_validation_must_match

    is ValidationError.TooShort, is ValidationError.TooLong, is ValidationError.TooSmall, is ValidationError.TooLarge,
    is ValidationError.NotBefore, is ValidationError.NotAfter, is ValidationError.TooYoung,
    -> null
}

/** The errors that carry a limit, passed as an argument (a plural for counts). */
private fun ValidationError.limitMessage(): UiText = when (this) {
    is ValidationError.TooShort -> UiText.Plural(Res.plurals.common_validation_too_short, min, min)

    is ValidationError.TooLong -> UiText.Plural(Res.plurals.common_validation_too_long, max, max)

    is ValidationError.TooSmall -> UiText.Resource(Res.string.common_validation_too_small, min.asLimit())

    is ValidationError.TooLarge -> UiText.Resource(Res.string.common_validation_too_large, max.asLimit())

    // shortcut: ISO dates in the text; format them with LocaleFormat once a form shows a date limit to users.
    is ValidationError.NotBefore -> UiText.Resource(Res.string.common_validation_not_before, date.toString())

    is ValidationError.NotAfter -> UiText.Resource(Res.string.common_validation_not_after, date.toString())

    is ValidationError.TooYoung -> UiText.Plural(Res.plurals.common_validation_too_young, minYears, minYears)

    else -> UiText.Resource(Res.string.common_validation_invalid) // unreachable: plainMessage covers every other case
}

/** Shown under a field whose async check couldn't run. */
public val AsyncUnavailableMessage: UiText = UiText.Resource(Res.string.common_validation_unavailable)

/** The default for any error: a [ValidationError]'s message, the first failure of an [AllFailed] (through [resolve]), or a generic one. */
internal fun Error.defaultMessage(resolve: (Error) -> UiText): UiText = when (this) {
    is ValidationError -> toUiText()
    is AllFailed<*> -> errors.firstOrNull()?.let(resolve) ?: UiText.Resource(Res.string.common_validation_invalid)
    else -> UiText.Resource(Res.string.common_validation_invalid)
}

/** `18`, not `18.0`: a whole-number limit reads as one. shortcut: no locale grouping or decimal separator yet. */
private fun Number.asLimit(): String = when {
    this is Double && this % 1.0 == 0.0 && this in LONG_RANGE -> toLong().toString()
    this is Float && this % 1f == 0f -> toLong().toString()
    else -> toString()
}

private val LONG_RANGE = Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()