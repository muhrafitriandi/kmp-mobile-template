package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.security.integrity.IntegritySignal
import org.koin.core.annotation.Single

/** What the app does when an [IntegritySignal] is raised. */
enum class IntegrityAction {
    /** Nothing. */
    Ignore,

    /** Counted in analytics; the user sees nothing. */
    Report,

    /** Counted, and the user is told once per app start. They can go on. */
    Warn,

    /** Counted, and the app can't be used until the signal is gone. Shut out only what you are sure about: every check can be wrong (ADR 0031). */
    Block,
}

/** The app's decision per signal (ADR 0031). Change it here; whether the checks run at all is the environment's (`dev`: no). */
fun interface IntegrityPolicy {
    fun actionFor(signal: IntegritySignal): IntegrityAction
}

@Single
internal class IntegrityPolicyImpl : IntegrityPolicy {
    override fun actionFor(signal: IntegritySignal): IntegrityAction = when (signal) {
        IntegritySignal.DEVELOPER_OPTIONS,
        IntegritySignal.ROOTED,
        IntegritySignal.HOOKED,
        IntegritySignal.REPACKAGED,
        IntegritySignal.HARMFUL_APP,
        IntegritySignal.SCREEN_CONTROL_APP,
        -> IntegrityAction.Warn

        // Only possible with developer options on, which already warns.
        IntegritySignal.USB_DEBUGGING,
        IntegritySignal.DEBUGGER,
        IntegritySignal.EMULATOR,
        // Never more than this: it would shut out people who need a screen reader.
        IntegritySignal.ACCESSIBILITY_SERVICE,
        -> IntegrityAction.Report
    }
}