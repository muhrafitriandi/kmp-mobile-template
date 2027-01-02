package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.isTransient

/**
 * The default mapping of a repository result to an outcome: transient errors (no connection, timeouts, 429, 5xx, a
 * login that expired, an unknown network error) retry, everything else fails for good. A handler with a feature error maps it itself, with an
 * exhaustive `when`.
 */
fun Result<*, DataError>.toTaskOutcome(): TaskOutcome = when (this) {
    is Result.Success -> TaskOutcome.Success
    is Result.Failure -> error.toTaskOutcome()
}

/** The outcome a [DataError] leads to: see [Result.toTaskOutcome]. */
fun DataError.toTaskOutcome(): TaskOutcome = when (this) {
    is DataError.Network -> if (isTransient) TaskOutcome.Retry("network $name") else TaskOutcome.Failure("network $name")
    is DataError.Api -> if (isTransient) TaskOutcome.Retry("api $code") else TaskOutcome.Failure("api $code")
    is DataError.Local -> TaskOutcome.Failure("local $name")
}