package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.accessibility.disableAccessibilityChecks
import androidx.compose.ui.test.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import com.google.android.apps.common.testing.accessibility.framework.integrations.AccessibilityViewCheckException

@OptIn(ExperimentalTestApi::class)
actual fun ComposeUiTest.enablePlatformAccessibilityChecks() = enableAccessibilityChecks()

@OptIn(ExperimentalTestApi::class)
actual fun ComposeUiTest.withoutPlatformAccessibilityChecks(block: ComposeUiTest.() -> Unit) {
    disableAccessibilityChecks()
    try {
        block()
    } finally {
        enableAccessibilityChecks()
    }
}

@OptIn(ExperimentalTestApi::class)
internal actual fun ComposeUiTest.platformAccessibilityProblem(): String? = try {
    onAllNodes(isRoot()).onFirst().tryPerformAccessibilityChecks()
    null
} catch (failure: AccessibilityViewCheckException) {
    failure.message
}