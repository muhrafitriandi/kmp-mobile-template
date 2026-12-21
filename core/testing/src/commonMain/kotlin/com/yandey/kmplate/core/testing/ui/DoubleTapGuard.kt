package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Waits, in real time, until a tap would open another screen. The navigator ignores a push within 300 ms of the last
 * screen being shown (`BackStackNavigator.DEFAULT_PUSH_WINDOW`, measured on the real clock, not the test's), so a test
 * that opens a screen and right away taps something on it that opens the next one waits here first, as a person would.
 * A fast simulator otherwise taps inside the window and the second screen never opens.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitPastTheDoubleTapGuard() {
    val shown = TimeSource.Monotonic.markNow()
    // waitUntil renders frames while it waits, and times out on the real clock.
    waitUntil(timeoutMillis = 5_000) { shown.elapsedNow() > DoubleTapGuardWait }
}

/** A little longer than the navigator's push window. */
private val DoubleTapGuardWait = 400.milliseconds