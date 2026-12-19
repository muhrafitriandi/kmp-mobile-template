package com.yandey.kmplate

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import com.yandey.kmplate.appearance.APPEARANCE_WAIT_LIMIT
import kotlin.time.Duration.Companion.seconds

/**
 * [ComposeUiTest.setContent] for the app's frame. `AppShell` draws nothing until the stored theme is known (ADR 0023),
 * which arrives from the app scope, off the test's clock, so idling alone doesn't wait for it. This waits until the shell
 * has drawn something: within [APPEARANCE_WAIT_LIMIT] in the app, with a margin for a slow simulator here.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setShellContent(content: @Composable () -> Unit) {
    setContent(content)
    waitUntil("the shell drew its first screen", (APPEARANCE_WAIT_LIMIT + SLOW_MACHINE_MARGIN).inWholeMilliseconds) {
        onRoot(useUnmergedTree = true).fetchSemanticsNode().children.isNotEmpty()
    }
}

private val SLOW_MACHINE_MARGIN = 4.seconds