package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.security.integrity.IntegritySignal
import org.koin.core.annotation.Single

/** What the app does when an [IntegritySignal] is raised. */
enum class IntegrityAction {
    /** Nothing. */
    Ignore,

    /** Counted in analytics; the user sees nothing. */
    Report,

    /**
     * Counted, and the app can't be used until the signal is gone ([IntegritySheet]). There is no action between this and
     * [Report]: a warning with a way around it protects nobody. Every check can be wrong, so a false one shuts out a user (ADR 0031).
     */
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
        -> IntegrityAction.Block

        // Only possible with developer options on, which already blocks.
        IntegritySignal.USB_DEBUGGING,
        IntegritySignal.DEBUGGER,
        IntegritySignal.EMULATOR,
        // Never more than this: it would shut out people who need a screen reader.
        IntegritySignal.ACCESSIBILITY_SERVICE,
        -> IntegrityAction.Report
    }
}