package com.yandey.kmplate.core.common.validation

import com.yandey.kmplate.core.common.result.Error

/**
 * A check that needs I/O, such as "is this username taken?". The interface lives here; a feature's domain implements it around a
 * use case; `core:presentation` runs it only after the field's [Validator]s pass, debounced and cancelled when the value changes
 * (ADR 0012).
 */
public fun interface AsyncValidator<in I, out E : Error> {
    /** Checks [input]: [AsyncValidation.Unavailable] when the check itself couldn't run. */
    public suspend fun validate(input: I): AsyncValidation<E>
}

/** The outcome of an [AsyncValidator]. [Unavailable] is neither valid nor invalid: the form shows it and lets the server decide. */
public sealed interface AsyncValidation<out E : Error> {
    /** The input passed. */
    public data object Valid : AsyncValidation<Nothing>

    /**
     * The input failed with [error].
     *
     * @property error Why it failed.
     */
    public data class Invalid<out E : Error>(val error: E) : AsyncValidation<E>

    /**
     * The check couldn't run (offline, a server error), described by [cause].
     *
     * @property cause Why the check couldn't run.
     */
    public data class Unavailable(val cause: Error) : AsyncValidation<Nothing>
}