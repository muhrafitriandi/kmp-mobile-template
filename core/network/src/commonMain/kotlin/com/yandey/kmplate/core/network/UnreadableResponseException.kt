package com.yandey.kmplate.core.network

/**
 * A successful response the app can't read, as it is reported (ADR 0029). It names only the type and the kind of failure:
 * the original exception quotes the response or the URL, which can hold user data.
 */
class UnreadableResponseException internal constructor(
    type: String,
    reason: String,
) : Exception("Cannot read $type: $reason")