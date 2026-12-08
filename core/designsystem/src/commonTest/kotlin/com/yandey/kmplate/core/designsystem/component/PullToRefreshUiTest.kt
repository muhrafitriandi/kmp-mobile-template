package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class PullToRefreshUiTest {
    @Test
    fun pullingDown_asksForARefresh() = runComposeUiTest {
        var refreshes = 0
        setList { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }

        assertEquals(1, refreshes, "PTR-PROBE default refreshes=$refreshes")
    }

    // TEMPORARY probes (KMP-1303): which part stops the pull on iOS.
    @Test
    fun probe_withoutOverscroll() = runComposeUiTest {
        var refreshes = 0
        setList { CompositionLocalProvider(LocalOverscrollFactory provides null) { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }

        assertEquals(1, refreshes, "PTR-PROBE noOverscroll refreshes=$refreshes")
    }

    @Test
    fun probe_slowSwipe() = runComposeUiTest {
        var refreshes = 0
        setList { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom, durationMillis = 1_000) }

        assertEquals(1, refreshes, "PTR-PROBE slowSwipe refreshes=$refreshes")
    }

    @Test
    fun probe_waitForIdle() = runComposeUiTest {
        var refreshes = 0
        setList { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }
        waitForIdle()

        assertEquals(1, refreshes, "PTR-PROBE waitForIdle refreshes=$refreshes")
    }

    @Test
    fun probe_waitUntil() = runComposeUiTest {
        var refreshes = 0
        setList { PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) { it() } }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }
        val reached = runCatching { waitUntil(timeoutMillis = 3_000) { refreshes > 0 } }.isSuccess

        assertEquals(1, refreshes, "PTR-PROBE waitUntil reached=$reached refreshes=$refreshes")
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