package com.yandey.kmplate.core.platform

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test

/** The real pages of the system settings, on the Android version the test runs on. */
class SystemSettingsPagesTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val actions = ExternalActionsImpl(instrumentation.targetContext, TestAppDispatchers(Dispatchers.Default))

    /** Asked through the shell: an app isn't told about every other app. */
    @Test
    fun everySettingsPage_existsOnThisAndroidVersion() = SystemSettingsPage.entries.forEach { page ->
        val answer = shell("cmd package resolve-activity --brief -a ${ExternalIntents.systemSettings(page).action}")

        withClue("$page: $answer") { answer.contains("com.android.settings/") shouldBe true }
    }

    /** The page closes itself when it thinks nothing is missing, so a page that exists isn't enough. */
    @Test
    fun theBiometricsPage_staysOpen_onAPhoneWithoutAFingerprint() {
        try {
            actions.openSystemSettings(SystemSettingsPage.Biometrics) shouldBe Result.Success(Unit)
            SystemClock.sleep(PAGE_SETTLES_MS)

            val onTop = shell("dumpsys activity activities").lines().filter { "ResumedActivity" in it }.joinToString("\n")
            withClue(onTop) { onTop.contains("com.android.settings/") shouldBe true }
        } finally {
            shell("input keyevent KEYCODE_HOME")
        }
    }

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.reader().readText() }

    private companion object {
        /** Long enough for the page to open on a slow emulator, and to close again if it wants to. */
        const val PAGE_SETTLES_MS = 5_000L
    }
}