package com.yandey.kmplate.core.security.integrity

import android.os.Build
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
    fun anAppThatCanTapForTheUser_isFound_evenWhileItsServiceIsOff() {
        // This test's own APK has such a service (TapsForYouService). Android older than 12 can't tell it from a tool for blind users.
        val expected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) IntegritySignal.SCREEN_CONTROL_APP else null

        ScreenControlAppsCheck(context).find()?.signal shouldBe expected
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