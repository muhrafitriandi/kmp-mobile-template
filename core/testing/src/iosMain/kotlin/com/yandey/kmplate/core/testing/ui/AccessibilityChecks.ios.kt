package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi

/** Compose on iOS has no automatic accessibility checker; VoiceOver is checked by hand (kmp-ui-testing). */
@OptIn(ExperimentalTestApi::class)
actual fun ComposeUiTest.enablePlatformAccessibilityChecks() = Unit

@OptIn(ExperimentalTestApi::class)
actual fun ComposeUiTest.withoutPlatformAccessibilityChecks(block: ComposeUiTest.() -> Unit) = block()

@OptIn(ExperimentalTestApi::class)
internal actual fun ComposeUiTest.platformAccessibilityProblem(): String? = null