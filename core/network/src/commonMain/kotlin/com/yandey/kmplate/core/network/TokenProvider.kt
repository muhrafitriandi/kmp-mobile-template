package com.yandey.kmplate.core.network

import io.ktor.client.plugins.auth.providers.BearerTokens

/**
 * Supplies the bearer tokens for the `Auth` plugin. Implemented by whoever owns authentication (tokens in `SecureStore`,
 * refresh against the backend). Concurrent 401s share one [refresh] call: Ktor's `Auth` plugin already makes refresh
 * single-flight (proved by `TokenRefreshTest`), so an implementation needs no lock of its own for calls from the client.
 */
public interface TokenProvider {
    /** The stored tokens, or null when signed out (requests are then sent without `Authorization`). */
    public suspend fun current(): BearerTokens?

    /** Called after a 401. Returns new tokens, or null when the session is over (the caller signs the user out). */
    public suspend fun refresh(): BearerTokens?
}