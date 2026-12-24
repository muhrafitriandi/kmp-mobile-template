package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetMessage
import com.yandey.kmplate.core.presentation.sheet.SheetResult
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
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
    private val device = FakeDeviceIntegrity()
    private val sheets = SheetController()
    private val externalActions = FakeExternalActions()
    private val analytics = FakeAnalytics()

    private fun TestScope.gate(policy: IntegrityPolicy = IntegrityPolicyImpl()) =
        IntegrityGate(device, policy, sheets, externalActions, analytics, FakeCrashReporter(), ApplicationScope(backgroundScope))

    private suspend fun TestScope.shown(): SheetMessage? {
        runCurrent()
        return sheets.current.first()
    }

    private suspend fun TestScope.answer(result: SheetResult) {
        sheets.onResult(checkNotNull(shown()), result)
        runCurrent()
    }

    @Test
    fun aSafeDevice_seesNothing() = runTest {
        gate().onForeground()

        shown() shouldBe null
        analytics.events shouldBe emptyList()
    }

    @Test
    fun aWarning_opensByItself_oncePerAppStart() = runTest {
        device.findings = listOf(developerOptions)
        val gate = gate()

        gate.onForeground()
        shown() shouldBe developerOptions.toSheetMessage(blocking = false)
        answer(SheetResult.Dismissed)
        gate.onForeground()

        shown() shouldBe null
        externalActions.calls shouldBe emptyList()
        analytics.events shouldBe listOf("integrity_signal {signal=developer_options}")
    }

    @Test
    fun whatIsFoundOnALaterReturn_isStillWarnedAbout() = runTest {
        val gate = gate()
        gate.onForeground()
        shown() shouldBe null

        device.findings = listOf(harmfulApp)
        gate.onForeground()

        shown() shouldBe harmfulApp.toSheetMessage(blocking = false)
    }

    @Test
    fun twoFindings_areShownOneAfterTheOther_andTheButtonOpensTheRightSettings() = runTest {
        device.findings = listOf(developerOptions, harmfulApp)
        gate().onForeground()

        answer(SheetResult.Primary)
        answer(SheetResult.Primary)

        shown() shouldBe null
        externalActions.calls shouldBe listOf("openSystemSettings DeveloperOptions", "openSystemSettings InstalledApps")
    }

    @Test
    fun comingBackWhileTheSheetIsOpen_opensNoSecondOne() = runTest {
        device.findings = listOf(developerOptions)
        val gate = gate()
        gate.onForeground()
        shown()

        gate.onForeground()
        answer(SheetResult.Secondary)

        shown() shouldBe null
    }

    @Test
    fun aBlockingSheet_comesBackUntilTheSignalIsGone() = runTest {
        device.findings = listOf(developerOptions)
        gate { IntegrityAction.Block }.onForeground()

        shown() shouldBe developerOptions.toSheetMessage(blocking = true)
        answer(SheetResult.Primary)
        shown() shouldBe developerOptions.toSheetMessage(blocking = true)
        device.findings = emptyList()
        answer(SheetResult.Secondary)

        shown() shouldBe null
    }

    @Test
    fun aReportedSignal_isCountedOnly_withoutItsDetails_andAnIgnoredOneNotEvenThat() = runTest {
        device.findings = listOf(developerOptions, harmfulApp)
        gate { if (it == IntegritySignal.HARMFUL_APP) IntegrityAction.Report else IntegrityAction.Ignore }.onForeground()

        shown() shouldBe null
        analytics.events shouldBe listOf("integrity_signal {signal=harmful_app}")
    }
}