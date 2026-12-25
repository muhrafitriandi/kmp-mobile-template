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

/**
 * Runs [block] with the accessibility checks off, then turns them on again. Only for input that must land without a
 * frame in between (`mainClock.autoAdvance = false`): on Android the checks inspect the screen before every `perform*`,
 * and that lets a frame pass. Say in a comment why the test needs it.
 */
@OptIn(ExperimentalTestApi::class)
expect fun ComposeUiTest.withoutPlatformAccessibilityChecks(block: ComposeUiTest.() -> Unit)

/** What the accessibility checks find on the screen now, as text instead of a failed test. Null when they find nothing. */
@OptIn(ExperimentalTestApi::class)
internal expect fun ComposeUiTest.platformAccessibilityProblem(): String?