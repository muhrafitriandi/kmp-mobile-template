package com.yandey.kmplate.core.security.integrity

import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On the simulator: it is one, it isn't jailbroken although it shows the Mac's files, and nothing traces or hooks a test run. */
class IosIntegrityChecksTest {
    @Test
    fun onlyTheSimulator_isRaised_inATestRun() {
        listOf(SimulatorCheck(), JailbreakCheck(), HookingCheck(), DebuggerCheck()).mapNotNull { it.find()?.signal } shouldBe listOf(IntegritySignal.EMULATOR)
    }

    @Test
    fun theLoadedLibraries_canBeListed_soTheHookingCheckHasSomethingToLookAt() {
        loadedLibraries().any { it.contains("libSystem") } shouldBe true
    }
}