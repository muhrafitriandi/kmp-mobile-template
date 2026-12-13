package com.yandey.kmplate.core.common.result

/** Marker for every typed error. Shadows `kotlin.Error` on import, on purpose (ADR 0003). */
public interface Error

/** Outcome of an operation that can fail in an expected way. Shadows `kotlin.Result` on import, on purpose (ADR 0003). */
public sealed interface Result<out D, out E : Error> {
    public data class Success<out D>(val data: D) : Result<D, Nothing>

    public data class Failure<out E : Error>(val error: E) : Result<Nothing, E>
}

public typealias EmptyResult<E> = Result<Unit, E>

public inline fun <D, E : Error, R> Result<D, E>.map(transform: (D) -> R): Result<R, E> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Failure -> this
}

public inline fun <D, E : Error, F : Error> Result<D, E>.mapError(transform: (E) -> F): Result<D, F> = when (this) {
    is Result.Success -> this
    is Result.Failure -> Result.Failure(transform(error))
}

public inline fun <D, E : Error, R> Result<D, E>.flatMap(transform: (D) -> Result<R, E>): Result<R, E> = when (this) {
    is Result.Success -> transform(data)
    is Result.Failure -> this
}

public inline fun <D, E : Error, R> Result<D, E>.fold(onSuccess: (D) -> R, onFailure: (E) -> R): R = when (this) {
    is Result.Success -> onSuccess(data)
    is Result.Failure -> onFailure(error)
}

public inline fun <D, E : Error> Result<D, E>.onSuccess(action: (D) -> Unit): Result<D, E> = also { if (it is Result.Success) action(it.data) }

public inline fun <D, E : Error> Result<D, E>.onFailure(action: (E) -> Unit): Result<D, E> = also { if (it is Result.Failure) action(it.error) }

public fun <D, E : Error> Result<D, E>.getOrNull(): D? = (this as? Result.Success)?.data

/** The data, or [onFailure]'s value for the error. [onFailure] may also `return` from the caller: the early exit of a sequence of steps. */
public inline fun <D, E : Error> Result<D, E>.getOrElse(onFailure: (E) -> D): D = when (this) {
    is Result.Success -> data
    is Result.Failure -> onFailure(error)
}

public fun <D, E : Error> Result<D, E>.asEmptyResult(): EmptyResult<E> = map { }