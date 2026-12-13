package com.yandey.kmplate.core.common.result

/**
 * Both values, combined by [transform], when both succeed; otherwise the first failure, in reading order. For steps that
 * don't depend on each other, such as two lookups a submit needs. Both results already exist: nothing is short-circuited.
 */
public inline fun <A, B, E : Error, R> Result<A, E>.zip(other: Result<B, E>, transform: (A, B) -> R): Result<R, E> = when (this) {
    is Result.Failure -> this

    is Result.Success -> when (other) {
        is Result.Failure -> other
        is Result.Success -> Result.Success(transform(data, other.data))
    }
}

/**
 * Handles an expected failure: [transform] turns the error into a new result, a fallback success or another error type.
 * A success passes through untouched. Use it for the failure a caller can deal with ("not found" → `null`), not to hide
 * every error.
 */
public inline fun <D, E : Error, F : Error> Result<D, E>.recover(transform: (E) -> Result<D, F>): Result<D, F> = when (this) {
    is Result.Success -> this
    is Result.Failure -> transform(error)
}

/**
 * Runs a step that can fail but has no value of its own (save, log, send) after a success, and keeps the original value.
 * The step's failure becomes the result. Unlike [onSuccess], the step's outcome counts.
 */
public inline fun <D, E : Error> Result<D, E>.andThen(step: (D) -> EmptyResult<E>): Result<D, E> = when (this) {
    is Result.Failure -> this

    is Result.Success -> when (val outcome = step(data)) {
        is Result.Failure -> outcome
        is Result.Success -> this
    }
}