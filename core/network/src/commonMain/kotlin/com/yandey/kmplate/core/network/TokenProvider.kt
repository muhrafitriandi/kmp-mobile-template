package com.yandey.kmplate.core.network

import io.ktor.client.plugins.auth.providers.BearerTokens

/**
 * Supplies the bearer tokens for the `Auth` plugin. Implemented by whoever owns authentication (tokens in `SecureStore`,
 * refresh against the backend). Concurrent 401s share one [refresh] call: Ktor's `Auth` plugin already makes refresh
 * single-flight (proved by `TokenRefreshTest`), so an implementation needs no lock of its own for calls from the client.
 */
interface TokenProvider {
    /** The stored tokens, or null when signed out (requests are then sent without `Authorization`). */
    suspend fun current(): BearerTokens?

    /**
     * Called after a 401. Returns new tokens, or null when the server says the login is over: forget the stored tokens then,
     * and the app's frame tells the user ([LoginExpiry]). When the server can't be reached, throw what the request threw:
     * the login may still be good, so the user stays logged in.
     */
    suspend fun refresh(): BearerTokens?
}