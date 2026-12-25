package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class IntegrityGateTest {
    private class FakeAnalytics : Analytics {
        val events = mutableListOf<String>()

        override fun logEvent(name: String, params: Map<String, String>) {
            events += "$name $params"
        }

        override fun setUserProperty(name: String, value: String?) = Unit
    }

    private val developerOptions = IntegrityFinding(IntegritySignal.DEVELOPER_OPTIONS)
    private val harmfulApp = IntegrityFinding(IntegritySignal.HARMFUL_APP, details = listOf("Lucky Patcher"))
    private val autoClicker = IntegrityFinding(IntegritySignal.SCREEN_CONTROL_APP, details = listOf("Auto Clicker"))
    private val device = FakeDeviceIntegrity()
    private val externalActions = FakeExternalActions()
    private val analytics = FakeAnalytics()

    private fun TestScope.gate(policy: IntegrityPolicy = IntegrityPolicyImpl()) =
        IntegrityGate(device, policy, externalActions, analytics, FakeCrashReporter(), ApplicationScope(backgroundScope))

    /** The user leaves the app and comes back to it, without closing it. */
    private fun TestScope.comeBack(gate: IntegrityGate) {
        gate.stop()
        gate.start()
        runCurrent()
    }

    @Test
    fun aSafeDevice_isNotStopped() = runTest {
        val gate = gate()
        gate.start()
        runCurrent()

        gate.blockedBy.value shouldBe null
        analytics.events shouldBe emptyList()
    }

    @Test
    fun anAppThatWasRemovedAndInstalledAgain_isFoundAgain_withoutARestart() = runTest {
        val gate = gate()
        device.findings = listOf(autoClicker)
        comeBack(gate)
        gate.blockedBy.value shouldBe autoClicker

        device.findings = emptyList()
        comeBack(gate)
        gate.blockedBy.value shouldBe null

        device.findings = listOf(autoClicker)
        comeBack(gate)
        gate.blockedBy.value shouldBe autoClicker
        analytics.events shouldBe List(2) { "integrity_signal {signal=screen_control_app}" }
    }

    @Test
    fun checkingAgain_orComingBack_doesNotOpenTheApp_whileTheSignalIsThere() = runTest {
        device.findings = listOf(developerOptions)
        val gate = gate()
        val seen = mutableListOf<IntegrityFinding?>()
        backgroundScope.launch { gate.blockedBy.collect { seen += it } }
        comeBack(gate)

        repeat(3) { comeBack(gate) }

        seen shouldBe listOf(null, developerOptions)
        analytics.events shouldBe listOf("integrity_signal {signal=developer_options}")
    }

    @Test
    fun aChangeWhileTheAppStaysVisible_isNoticedToo_butNotAfterItIsLeft() = runTest {
        val gate = gate()
        comeBack(gate)

        device.findings = listOf(harmfulApp)
        advanceTimeBy(IntegrityGate.INTERVAL)
        runCurrent()
        gate.blockedBy.value shouldBe harmfulApp

        gate.stop()
        device.findings = emptyList()
        advanceTimeBy(IntegrityGate.INTERVAL * 3)
        gate.blockedBy.value shouldBe harmfulApp
    }

    @Test
    fun twoSignals_blockOneAfterTheOther() = runTest {
        device.findings = listOf(harmfulApp, developerOptions)
        val gate = gate()
        comeBack(gate)
        gate.blockedBy.value shouldBe developerOptions

        device.findings = listOf(harmfulApp)
        comeBack(gate)

        gate.blockedBy.value shouldBe harmfulApp
    }

    @Test
    fun theFix_opensTheRightSettings_andNothingWhereThereIsNone() = runTest {
        val gate = gate()

        listOf(developerOptions, harmfulApp, IntegrityFinding(IntegritySignal.ROOTED)).forEach(gate::openFix)

        externalActions.calls shouldBe listOf("openSystemSettings DeveloperOptions", "openSystemSettings InstalledApps")
    }

    @Test
    fun aReportedSignal_isCountedOnly_withoutItsDetails_andAnIgnoredOneNotEvenThat() = runTest {
        device.findings = listOf(developerOptions, harmfulApp)
        val gate = gate { if (it == IntegritySignal.HARMFUL_APP) IntegrityAction.Report else IntegrityAction.Ignore }
        comeBack(gate)

        gate.blockedBy.value shouldBe null
        analytics.events shouldBe listOf("integrity_signal {signal=harmful_app}")
    }
}