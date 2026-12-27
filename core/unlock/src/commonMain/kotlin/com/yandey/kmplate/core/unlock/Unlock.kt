package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.Composable

/** Asks for the phone's owner: by fingerprint, by face, or by the phone's passcode (ADR 0046). */
fun interface Unlock {
    /** Shows the system's question, with [reason] in it: what opens, in the user's language, never empty. */
    fun request(reason: String)
}

/** The answer to one [Unlock.request]. */
enum class UnlockResult {
    /** It is the phone's owner. */
    UNLOCKED,

    /** The user closed the question, or didn't pass it. Stay closed, and let them try again. */
    REFUSED,

    /** The phone has no passcode, so there is nothing to ask for. Say so: only the phone's settings change it. */
    NO_SCREEN_LOCK,
}

/**
 * The question for this screen. Call it in the Entry, ask from an effect, and send [onResult] to the ViewModel as an
 * event. It protects the screen, not the data behind it (ADR 0046).
 */
@Composable
expect fun rememberUnlock(onResult: (UnlockResult) -> Unit): Unlock