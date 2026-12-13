package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError

/**
 * One rule: checks an input and returns the **parsed** value ("parse, don't validate"): text in, `Int` out. What a form submits is
 * what its rules returned, never the raw text again (ADR 0012, kmp-form-validation). Build rules from [Rules] and [Normalize],
 * combine them with [then], [and], [all], [optional] and [map]. A combined rule is a value: name it, reuse it, test it alone.
 */
public fun interface Validator<in I, out O, out E : Error> {
    /** The parsed value of [input], or the first rule it breaks. */
    public fun validate(input: I): Result<O, E>
}

/** Pipes this rule's output into [next]: parse, then check the parsed value. The first failure wins. */
public infix fun <I, M, O, E : Error> Validator<I, M, E>.then(next: Validator<M, O, E>): Validator<I, O, E> = Validator { input -> validate(input).flatMap(next::validate) }

/** Runs [other] on the **same** input once this rule passes, and keeps this rule's output. The first failure wins. */
public infix fun <I, O, E : Error> Validator<I, O, E>.and(other: Validator<I, *, E>): Validator<I, O, E> =
    Validator { input -> validate(input).flatMap { output -> other.validate(input).map { output } } }

/**
 * Every failure of [rules] on the same input, in order, for a checklist (a password's rules). Returns the input unchanged.
 *
 * @property errors Every failure, in the order of the rules.
 */
public data class AllFailed<out E : Error>(val errors: List<E>) : Error

/** Runs every rule on the same input and collects **all** failures in [AllFailed], unlike [and], which stops at the first. */
public fun <I, E : Error> all(vararg rules: Validator<I, *, E>): Validator<I, I, AllFailed<E>> = Validator { input ->
    val errors = rules.mapNotNull { rule -> (rule.validate(input) as? Result.Failure)?.error }
    if (errors.isEmpty()) Result.Success(input) else Result.Failure(AllFailed(errors))
}

/** An empty or whitespace-only input passes as `null`; anything else must pass this rule. For fields a user may leave out. */
public fun <O, E : Error> Validator<String, O, E>.optional(): Validator<String, O?, E> =
    Validator { input -> if (input.isBlankOrInvisible()) Result.Success(null) else validate(input) }

/** Transforms the parsed value: `int() map ::Age`. */
public infix fun <I, O, R, E : Error> Validator<I, O, E>.map(transform: (O) -> R): Validator<I, R, E> = Validator { input -> validate(input).map(transform) }

/** Replaces this rule's error, for a form that wants its own error type for a generic rule. */
public infix fun <I, O, E : Error, F : Error> Validator<I, O, E>.mapError(transform: (E) -> F): Validator<I, O, F> = Validator { input -> validate(input).mapError(transform) }