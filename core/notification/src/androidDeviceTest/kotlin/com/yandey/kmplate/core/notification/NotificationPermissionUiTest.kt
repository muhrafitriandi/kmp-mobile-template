package com.yandey.kmplate.core.notification

import android.Manifest
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class NotificationPermissionUiTest {
    @Test
    fun whenAllowed_theAnswerComesWithoutAQuestion() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        allowNotifications()
        val answers = mutableListOf<Boolean>()
        lateinit var permission: NotificationPermission
        setContent {
            val remembered = rememberNotificationPermission { answers += it }
            SideEffect { permission = remembered }
        }

        runOnIdle { permission.request() }

        runOnIdle { answers shouldBe listOf(true) }
    }
}

/** Before Android 13 a freshly installed app may show notifications without asking. */
internal fun allowNotifications() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val test = InstrumentationRegistry.getInstrumentation()
    test.uiAutomation.grantRuntimePermission(test.targetContext.packageName, Manifest.permission.POST_NOTIFICATIONS)
}