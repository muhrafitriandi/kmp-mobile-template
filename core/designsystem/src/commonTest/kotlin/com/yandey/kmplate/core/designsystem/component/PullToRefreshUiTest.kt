package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class PullToRefreshUiTest {
    @Test
    fun pullingDown_asksForARefresh() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var refreshes = 0
        setList { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }
        // onRefresh runs from the release animation's coroutine; on iOS it hasn't run yet when the swipe returns.
        waitForIdle()

        refreshes shouldBe 1
    }

    private fun ComposeUiTest.setList(wrapper: @Composable (list: @Composable () -> Unit) -> Unit) = setContent {
        AppTheme(dynamicColor = false) {
            wrapper { LazyColumn(Modifier.fillMaxSize().testTag(LIST)) { items(20) { Text("Row $it") } } }
        }
    }

    private companion object {
        const val LIST = "list"
    }
}