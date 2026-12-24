package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetResult
import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/**
 * Checks the device each time the app comes to the foreground and does what the [IntegrityPolicy] says about each
 * finding (ADR 0031): counts it, opens a sheet once per app start, or opens one that stays until the finding is gone.
 * `AppShell` calls it once the splash is over, so no screen knows about it.
 */
@Single
class IntegrityGate(
    private val integrity: DeviceIntegrity,
    private val policy: IntegrityPolicy,
    private val sheets: SheetController,
    private val externalActions: ExternalActions,
    private val analytics: Analytics,
    private val crashReporter: CrashReporter,
    private val scope: ApplicationScope,
) {
    // Both live as long as the process: "once" means once per app start.
    private val reported = mutableSetOf<IntegritySignal>()
    private val warned = mutableSetOf<IntegritySignal>()
    private var running: Job? = null

    /** Call it from the main thread, each time the app becomes visible. While a sheet of an earlier check is open, it does nothing. */
    fun onForeground() {
        if (running?.isActive == true) return
        running = scope.launch { check() }
    }

    private suspend fun check() {
        var findings = integrity.findings()
        findings.filter { policy.actionFor(it.signal) != IntegrityAction.Ignore }.forEach(::report)
        while (true) {
            val blocked = findings.firstOrNull { policy.actionFor(it.signal) == IntegrityAction.Block } ?: break
            show(blocked, blocking = true)
            findings = integrity.findings()
        }
        findings
            .filter { policy.actionFor(it.signal) == IntegrityAction.Warn && warned.add(it.signal) }
            .forEach { show(it, blocking = false) }
    }

    /** The signal only: which apps the user has is nobody's business. */
    private fun report(finding: IntegrityFinding) {
        if (!reported.add(finding.signal)) return
        val signal = finding.signal.name.lowercase()
        analytics.logEvent(EVENT, mapOf("signal" to signal))
        crashReporter.log("Integrity: $signal")
    }

    private suspend fun show(finding: IntegrityFinding, blocking: Boolean) {
        val result = sheets.show(finding.toSheetMessage(blocking))
        val fix = finding.signal.fixedIn
        if (result == SheetResult.Primary && fix != null) externalActions.openSystemSettings(fix)
    }

    private companion object {
        const val EVENT = "integrity_signal"
    }
}