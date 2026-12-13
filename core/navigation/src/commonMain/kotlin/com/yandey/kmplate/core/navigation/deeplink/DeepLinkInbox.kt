package com.yandey.kmplate.core.navigation.deeplink

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Links handed over by the platform (Android intents, iOS `onOpenURL`) until `NavigationHost` shows them. Buffered, so a
 * link that starts the app waits for the first composition; each link is shown once.
 */
public class DeepLinkInbox {
    private val pending = Channel<String>(Channel.BUFFERED)

    /** Each link handed over, once, in the order they came. */
    public val links: Flow<String> = pending.receiveAsFlow()

    /** Hands over [url] from the platform. Never suspends. */
    public fun open(url: String) {
        pending.trySend(url)
    }
}