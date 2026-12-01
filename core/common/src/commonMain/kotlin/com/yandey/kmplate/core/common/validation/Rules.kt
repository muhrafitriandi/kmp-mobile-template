package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result

// Generic rules; a form chains them with flatMap, so the first failing rule wins (kmp-form-validation).

fun <E : Error> requireNotBlank(value: String, error: E): EmptyResult<E> = if (value.isBlank()) Result.Failure(error) else Result.Success(Unit)

/**
 * Counts code points of the trimmed value: surrounding spaces never satisfy a minimum, and an emoji counts as one, not two UTF-16 chars.
 * shortcut: a multi-code-point grapheme (flag, ZWJ family emoji) still counts as several; needs a grapheme breaker if a form ever cares.
 */
fun <E : Error> requireMinLength(
    value: String,
    min: Int,
    error: E,
): EmptyResult<E> = if (value.trim().codePointCount() < min) Result.Failure(error) else Result.Success(Unit)

fun <E : Error> requireMatches(
    value: String,
    regex: Regex,
    error: E,
): EmptyResult<E> = if (regex.matches(value.trim())) Result.Success(Unit) else Result.Failure(error)

fun <E : Error> requireChecked(value: Boolean, error: E): EmptyResult<E> = if (value) Result.Success(Unit) else Result.Failure(error)

private fun String.codePointCount(): Int = indices.count { i -> !(this[i].isLowSurrogate() && i > 0 && this[i - 1].isHighSurrogate()) }