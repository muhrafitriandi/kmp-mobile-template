package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.ValidationError.MustMatch
import com.yandey.kmplate.core.common.validation.ValidationError.NotAnOption
import com.yandey.kmplate.core.common.validation.ValidationError.NotChecked
import com.yandey.kmplate.core.common.validation.ValidationError.Required

/**
 * The generic rules, each failing with a [ValidationError] that has a default message. They are grouped by kind in this file
 * (presence, choices, the escape hatch) and in `TextRules.kt`, `NumberRules.kt` and `DateRules.kt`, all called as `Rules.…`.
 * Text rules read the **trimmed** input but return it unchanged: put [Normalize.trim] first to submit it trimmed. Chain with
 * [then]: `Rules.required() then Rules.int() then Rules.atLeast(18)`.
 */
public object Rules

// ---- Presence ----

/** Fails on empty, whitespace-only or invisible-only text (zero-width spaces, direction marks). Returns the input. */
public fun Rules.required(): Validator<String, String, Required> = Validator { input -> if (input.isBlankOrInvisible()) fail(Required) else ok(input) }

/** Fails when nothing is chosen. For a picker whose value is `null` until the user chooses. */
public fun <T : Any> Rules.present(): Validator<T?, T, Required> = Validator { input -> if (input == null) fail(Required) else ok(input) }

// ---- Choices ----

/** A box that has to be checked, such as accepting the terms. */
public fun Rules.checked(): Validator<Boolean, Boolean, NotChecked> = Validator { input -> if (input) ok(true) else fail(NotChecked) }

/** One of [options]. */
public fun <T> Rules.oneOf(options: Collection<T>): Validator<T, T, NotAnOption> = Validator { input -> if (input in options) ok(input) else fail(NotAnOption) }

/** Equal to [other]: a confirmation repeats it. A form uses it in a cross-field rule, with the other field's current value. */
public fun <T> Rules.sameAs(other: T): Validator<T, T, MustMatch> = Validator { input -> if (input == other) ok(input) else fail(MustMatch) }

// ---- Escape hatch ----

/** Any check the library lacks, with the form's own [error]: `rule(UsernameError.HAS_SPACES) { ' ' !in it }`. */
public fun <I, E : Error> Rules.rule(error: E, predicate: (I) -> Boolean): Validator<I, I, E> = Validator { input -> if (predicate(input)) ok(input) else fail(error) }

internal fun <O> ok(value: O): Result<O, Nothing> = Result.Success(value)

internal fun <E : Error> fail(error: E): Result<Nothing, E> = Result.Failure(error)