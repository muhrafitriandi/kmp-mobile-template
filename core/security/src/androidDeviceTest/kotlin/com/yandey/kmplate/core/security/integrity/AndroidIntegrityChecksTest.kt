package com.yandey.kmplate.core.security.integrity

import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On CI's emulator: what must be raised there is, and what must not be isn't. */
class AndroidIntegrityChecksTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun anEmulator_isFound_andSoIsUsbDebugging_whichRunsThisTest() {
        EmulatorCheck().find()?.signal shouldBe IntegritySignal.EMULATOR
        UsbDebuggingCheck(context).find()?.signal shouldBe IntegritySignal.USB_DEBUGGING
    }

    @Test
    fun nothingElseIsFound_inATestRun() {
        HookingCheck().find() shouldBe null
        DebuggerCheck().find() shouldBe null
        HarmfulAppsCheck(context).find() shouldBe null
        AccessibilityServiceCheck(context).find() shouldBe null
    }

    @Test
    fun onlyAnotherCertificate_meansRepackaged() {
        withClue("no certificate to compare") { RepackagingCheck(context, IntegrityConfig(enabled = true, signingCertificate = null)).find() shouldBe null }
        withClue("another certificate") {
            RepackagingCheck(context, IntegrityConfig(enabled = true, signingCertificate = "0".repeat(64))).find()?.signal shouldBe
                IntegritySignal.REPACKAGED
        }
    }
}