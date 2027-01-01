package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.Composable

/** What a feature accepts as proof that it is the phone's owner (ADR 0046). Which sensor is used is the phone's choice. */
enum class UnlockPolicy {
    /** Fingerprint, face, or the phone's PIN, pattern or passcode. For a screen that should be private. */
    BIOMETRIC_OR_SCREEN_LOCK,

    /**
     * Fingerprint or face only, and on Android only the strongest class. The feature needs another way in, such as the
     * account's password: a finger can be wet, and a phone can have no sensor. It is no login by itself (ADR 0046).
     */
    BIOMETRIC_ONLY,
}

/** Asks for the phone's owner in the way its [UnlockPolicy] allows (ADR 0046). */
interface Unlock {
    /**
     * Whether [request] can ask now. Offer a [UnlockPolicy.BIOMETRIC_ONLY] button only then. The user can change it in the
     * phone's settings, so look again whenever the screen starts, and don't store it.
     */
    fun isReady(): Boolean

    /** Shows the system's question, with [reason] in it: what opens, in the user's language, never empty. */
    fun request(reason: String)
}

/** The answer to one [Unlock.request]. */
enum class UnlockResult {
    /** It is the phone's owner. */
    UNLOCKED,

    /** The user closed the question, or didn't pass it. They know why: stay closed, and let them try again. */
    REFUSED,

    /** The phone has no PIN, pattern or passcode, so there is nothing to ask for. Say so, and offer `SystemSettingsPage.ScreenLock`. */
    NO_SCREEN_LOCK,

    /**
     * Only a fingerprint or face counts ([UnlockPolicy.BIOMETRIC_ONLY]), and the phone has none that is strong enough. Say
     * so, and offer `SystemSettingsPage.Biometrics` or the feature's other way in.
     */
    NO_BIOMETRICS,

    /**
     * The phone can't check now: the sensor is missing, busy, broken or locked after too many tries, the question waited
     * too long, or the phone takes no passcode here (Android's Identity Check). Say so, and let them try again.
     */
    UNAVAILABLE,
}

/**
 * The question for this screen, with what the feature accepts in [policy]. Call it in the Entry, ask from an effect, and
 * send [onResult] to the ViewModel as an event. It protects the screen, not the data behind it (ADR 0046).
 */
@Composable
expect fun rememberUnlock(policy: UnlockPolicy, onResult: (UnlockResult) -> Unit): Unlock