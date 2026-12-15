package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result

/**
 * The default mapping of a repository result to an outcome: transient errors (no connection, timeouts, 429, 5xx, an
 * unknown network error) retry, everything else fails for good. A handler with a feature error maps it itself, with an
 * exhaustive `when`.
 */
fun Result<*, DataError>.toTaskOutcome(): TaskOutcome = when (this) {
    is Result.Success -> TaskOutcome.Success
    is Result.Failure -> error.toTaskOutcome()
}

/** The outcome a [DataError] leads to: see [Result.toTaskOutcome]. */
fun DataError.toTaskOutcome(): TaskOutcome = when (this) {
    is DataError.Network -> if (isTransient()) TaskOutcome.Retry("network $name") else TaskOutcome.Failure("network $name")
    is DataError.Api -> TaskOutcome.Failure("api $code")
    is DataError.Local -> TaskOutcome.Failure("local $name")
}

// Exhaustive on purpose: a new network error needs a decision here.
private fun DataError.Network.isTransient(): Boolean = when (this) {
    DataError.Network.NO_INTERNET,
    DataError.Network.REQUEST_TIMEOUT,
    DataError.Network.TOO_MANY_REQUESTS,
    DataError.Network.SERVER_ERROR,
    DataError.Network.SERVICE_UNAVAILABLE,
    DataError.Network.UNKNOWN,
    -> true

    DataError.Network.BAD_REQUEST,
    DataError.Network.UNAUTHORIZED,
    DataError.Network.FORBIDDEN,
    DataError.Network.NOT_FOUND,
    DataError.Network.CONFLICT,
    DataError.Network.PAYLOAD_TOO_LARGE,
    DataError.Network.SERIALIZATION,
    -> false
}