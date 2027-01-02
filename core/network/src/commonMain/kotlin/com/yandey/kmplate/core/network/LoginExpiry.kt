package com.yandey.kmplate.core.network

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.koin.core.annotation.Single

/**
 * Tells the app's frame that the user has to log in again (ADR 0050). The HTTP client reports it here when
 * [TokenProvider.refresh] has no new tokens, whichever feature or background task sent the request.
 */
@Single
class LoginExpiry {
    private val pending = Channel<Unit>(Channel.CONFLATED)

    /** Each expired login, once. One that nobody has seen yet waits, for example when a background task ran into it. */
    val expired: Flow<Unit> = pending.receiveAsFlow()

    internal fun onExpired() {
        pending.trySend(Unit)
    }
}