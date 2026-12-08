package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi

/**
 * Turns on the platform's automatic accessibility checks for the rest of the test. On Android, Google's Accessibility
 * Test Framework checks the screen on every `perform*` call (touch targets of at least 48 dp, labels, contrast) and fails
 * the test on an error. Compose on iOS has no such checker, so nothing happens there.
 *
 * Every UI test calls it first thing in `runComposeUiTest` (kmp-ui-testing; `CodingRulesTest` checks it).
 */
@OptIn(ExperimentalTestApi::class)
expect fun ComposeUiTest.enablePlatformAccessibilityChecks()