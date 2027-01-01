package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** A test device has no passcode. The question itself belongs to the system, so a person checks it on a phone. */
@OptIn(ExperimentalTestApi::class)
class UnlockUiTest {
    @Test
    fun withoutAPasscode_nothingUnlocks() = checkWithoutPasscode(UnlockPolicy.BIOMETRIC_OR_SCREEN_LOCK, listOf(UnlockResult.NO_SCREEN_LOCK))

    /** Some emulators have a fingerprint sensor, some have none. */
    @Test
    fun withoutAFingerprintOrFace_onlyBiometricsArentOffered() = checkWithoutPasscode(UnlockPolicy.BIOMETRIC_ONLY, listOf(UnlockResult.NO_BIOMETRICS, UnlockResult.UNAVAILABLE))

    private fun checkWithoutPasscode(policy: UnlockPolicy, expected: List<UnlockResult>) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val results = mutableListOf<UnlockResult>()
        lateinit var unlock: Unlock
        setContent {
            val remembered = rememberUnlock(policy) { results += it }
            SideEffect { unlock = remembered }
        }

        runOnIdle { unlock.isReady() shouldBe false }
        runOnIdle { unlock.request("Open your note") }

        runOnIdle { expected shouldContain results.single() }
    }
}