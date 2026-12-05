package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class PullToRefreshUiTest {
    @Test
    fun pullingDown_asksForARefresh() = runComposeUiTest {
        var refreshes = 0
        setContent {
            AppTheme(dynamicColor = false) {
                PullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }) {
                    LazyColumn(Modifier.fillMaxSize().testTag(LIST)) { items(20) { Text("Row $it") } }
                }
            }
        }

        onNodeWithTag(LIST).performTouchInput { swipeDown(startY = top, endY = bottom) }

        kotlin.test.assertEquals(1, refreshes, "PTR-PROBE refreshes=$refreshes")
    }

    private companion object {
        const val LIST = "list"
    }
}