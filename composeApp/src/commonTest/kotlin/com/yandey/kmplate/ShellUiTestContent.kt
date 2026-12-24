package com.yandey.kmplate

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import com.yandey.kmplate.startup.LaunchGate
import kotlin.time.Duration.Companion.seconds

/**
 * [ComposeUiTest.setContent] for the app's frame. `AppShell` draws nothing until the [LaunchGate] opens (ADR 0023), and
 * the preloads it waits for read files off the test's clock, so idling alone doesn't wait for them. This waits until the
 * shell has drawn something: within [LaunchGate.LIMIT] in the app, with a margin for a slow simulator here.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setShellContent(content: @Composable () -> Unit) {
    setContent(content)
    waitUntil("the shell drew its first screen", (LaunchGate.LIMIT + SLOW_MACHINE_MARGIN).inWholeMilliseconds) {
        // A sheet that opens at once has a root of its own.
        onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().any { it.children.isNotEmpty() }
    }
}

private val SLOW_MACHINE_MARGIN = 4.seconds