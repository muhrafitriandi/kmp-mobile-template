package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.accessibility.disableAccessibilityChecks
import androidx.compose.ui.test.accessibility.enableAccessibilityChecks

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