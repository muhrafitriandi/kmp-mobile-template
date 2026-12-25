package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Checks the device for as long as the app is on screen, and closes the app off while the [IntegrityPolicy] says so (ADR 0031).
 * It remembers no answer of the user: [blockedBy] is only ever what the last check found, so an app that was removed and
 * installed again is found again, and one that is gone opens the app by itself. `AppShell` draws it as [IntegritySheet].
 */
@Single
class IntegrityGate(
    private val integrity: DeviceIntegrity,
    private val policy: IntegrityPolicy,
    private val externalActions: ExternalActions,
    private val analytics: Analytics,
    private val crashReporter: CrashReporter,
    private val scope: ApplicationScope,
) {
    private val blocked = MutableStateFlow<IntegrityFinding?>(null)
    private var present = emptySet<IntegritySignal>()
    private var watching: Job? = null

    /** What keeps the user out right now, or null: the app can be used. */
    val blockedBy: StateFlow<IntegrityFinding?> = blocked.asStateFlow()

    /** Checks now and then every [INTERVAL], until [stop]. Call it each time the app becomes visible, and to check again at once. */
    fun start() {
        val previous = watching
        watching = scope.launch {
            // Its last check has to be over: an older answer must not replace a newer one.
            previous?.cancelAndJoin()
            while (true) {
                check()
                delay(INTERVAL)
            }
        }
    }

    /** The app isn't visible any more. [blockedBy] stays, so the app doesn't open for a moment when the user comes back. */
    fun stop() {
        watching?.cancel()
    }

    /** Opens the settings page where the user can undo [finding], if there is one. */
    fun openFix(finding: IntegrityFinding) {
        finding.signal.fixedIn?.let(externalActions::openSystemSettings)
    }

    private suspend fun check() {
        val findings = integrity.findings()
        val signals = findings.mapTo(mutableSetOf()) { it.signal }
        (signals - present).forEach(::report)
        present = signals
        // In the enum's order, so the sheet doesn't change its subject between two checks.
        blocked.value = findings.filter { policy.actionFor(it.signal) == IntegrityAction.Block }.minByOrNull { it.signal }
    }

    /** Each time a signal appears. The signal only: which apps the user has is nobody's business. */
    private fun report(signal: IntegritySignal) {
        if (policy.actionFor(signal) == IntegrityAction.Ignore) return
        val name = signal.name.lowercase()
        analytics.logEvent(EVENT, mapOf("signal" to name))
        crashReporter.log("Integrity: $name")
    }

    internal companion object {
        /** Also catches what changes while the app stays visible: in split screen, or from the quick settings. */
        val INTERVAL: Duration = 5.seconds
        private const val EVENT = "integrity_signal"
    }
}