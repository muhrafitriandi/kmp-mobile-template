package com.yandey.kmplate.core.network

import io.ktor.client.plugins.auth.providers.BearerTokens

/**
 * Supplies the bearer tokens for the `Auth` plugin. Implemented by whoever owns authentication (tokens in `SecureStore`,
 * refresh against the backend). Refresh must be single-flight: concurrent 401s share one refresh call.
 */
interface TokenProvider {
    /** The stored tokens, or null when signed out (requests are then sent without `Authorization`). */
    suspend fun current(): BearerTokens?

    /** Called after a 401. Returns new tokens, or null when the session is over (the caller signs the user out). */
    suspend fun refresh(): BearerTokens?
}