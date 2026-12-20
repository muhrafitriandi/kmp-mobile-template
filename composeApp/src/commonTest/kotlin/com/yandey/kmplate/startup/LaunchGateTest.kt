package com.yandey.kmplate.startup

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.startup.Preload
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

class LaunchGateTest {
    private class RecordingLogWriter : LogWriter() {
        val messages = mutableListOf<String>()

        override fun log(
            severity: Severity,
            message: String,
            tag: String,
            throwable: Throwable?,
        ) {
            messages += message
        }
    }

    private val log = RecordingLogWriter()

    private fun TestScope.gate(vararg preloads: Preload) = LaunchGate(preloads.toList(), ApplicationScope(backgroundScope), Logger(loggerConfigInit(log)))

    @Test
    fun withNothingToPreload_theGateIsOpenFromTheStart() = runTest {
        gate().isOpen.value shouldBe true
    }

    @Test
    fun theGateOpens_onlyWhenEveryPreloadIsDone_andRunsThemSideBySide() = runTest {
        val started = mutableListOf<String>()
        val theme = CompletableDeferred<Unit>()
        val biometrics = CompletableDeferred<Unit>()
        val gate = gate(
            Preload("theme") {
                started += "theme"
                theme.await()
            },
            Preload("biometrics") {
                started += "biometrics"
                biometrics.await()
            },
        )
        runCurrent()
        started shouldContainExactly listOf("theme", "biometrics")
        gate.isOpen.value shouldBe false

        theme.complete(Unit)
        runCurrent()
        gate.isOpen.value shouldBe false

        biometrics.complete(Unit)
        runCurrent()
        gate.isOpen.value shouldBe true
        log.messages shouldBe emptyList()
    }

    @Test
    fun aPreloadThatOutlastsTheLimit_doesNotKeepTheAppClosed_andIsNamedInTheLog() = runTest {
        val gate = gate(Preload("fast") {}, Preload("stuck_file.json") { awaitCancellation() })

        advanceTimeBy(LaunchGate.LIMIT - 1.milliseconds)
        gate.isOpen.value shouldBe false

        advanceTimeBy(2.milliseconds)
        gate.isOpen.value shouldBe true
        log.messages.single() shouldContain "[stuck_file.json]"
    }
}