package com.yandey.kmplate.core.security.integrity

import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DeviceIntegrityImplTest {
    private val rooted = IntegrityFinding(IntegritySignal.ROOTED)

    private fun TestScope.integrity(vararg checks: IntegrityCheck, enabled: Boolean = true) =
        DeviceIntegrityImpl(checks.toList(), IntegrityConfig(enabled, signingCertificate = null), TestAppDispatchers(StandardTestDispatcher(testScheduler)))

    @Test
    fun onlyWhatIsFound_isReturned_andItIsCheckedAgainEachTime() = runTest {
        var developerOptions = true
        val integrity = integrity({ IntegritySignal.DEVELOPER_OPTIONS.findingIf(developerOptions) }, { null })

        integrity.findings() shouldBe listOf(IntegrityFinding(IntegritySignal.DEVELOPER_OPTIONS))
        developerOptions = false
        integrity.findings() shouldBe emptyList()
    }

    @Test
    fun aCheckThatFails_isReported_andDoesNotHideTheOthers() = runTest {
        val failure = IllegalStateException("no such setting")
        val integrity = integrity({ throw failure }, { rooted })

        unexpectedFailuresDuring { integrity.findings() shouldBe listOf(rooted) } shouldBe listOf(failure)
    }

    @Test
    fun turnedOffByTheEnvironment_noCheckRuns() = runTest {
        integrity({ error("ran") }, enabled = false).findings() shouldBe emptyList()
    }
}