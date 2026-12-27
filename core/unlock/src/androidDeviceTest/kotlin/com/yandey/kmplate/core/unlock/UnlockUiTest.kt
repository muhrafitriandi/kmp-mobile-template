package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** A test device has no passcode. The question itself belongs to the system, so a person checks it on a phone. */
@OptIn(ExperimentalTestApi::class)
class UnlockUiTest {
    @Test
    fun withoutAPasscode_nothingUnlocks() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val results = mutableListOf<UnlockResult>()
        lateinit var unlock: Unlock
        setContent {
            val remembered = rememberUnlock { results += it }
            SideEffect { unlock = remembered }
        }

        runOnIdle { unlock.request("Open your note") }

        runOnIdle { results shouldBe listOf(UnlockResult.NO_SCREEN_LOCK) }
    }
}