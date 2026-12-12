package com.yandey.kmplate.core.presentation.paging

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** When `PagedLazyColumn` asks for a page, and its footers, on a device and the iOS simulator. */
@OptIn(ExperimentalTestApi::class)
class PagedLazyColumnUiTest {
    private val items = mutableStateOf(listOf(1))
    private val isLoadingMore = mutableStateOf(false)
    private val endReached = mutableStateOf(false)
    private val error = mutableStateOf<UiText?>(null)
    private var loadMoreCalls = 0
    private var retries = 0

    private fun ComposeUiTest.show() {
        setContent {
            AppTheme(dynamicColor = false) {
                PagedLazyColumn(
                    items = items.value,
                    key = { it },
                    isLoadingMore = isLoadingMore.value,
                    endReached = endReached.value,
                    onLoadMore = { loadMoreCalls++ },
                    loadMoreError = error.value,
                    onRetryLoadMore = { retries++ },
                    endOfList = { Text("The end") },
                    modifier = Modifier.fillMaxSize(),
                ) { Text("Item $it") }
            }
        }
    }

    @Test
    fun aShortList_asksForMore_onceForEachNewPage() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        waitForIdle()
        loadMoreCalls shouldBe 1

        items.value = listOf(1, 2)
        waitForIdle()

        loadMoreCalls shouldBe 2
    }

    @Test
    fun nothingIsAsked_atTheEnd_whileLoading_orForAnEmptyList() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        endReached.value = true
        show()
        waitForIdle()
        onNodeWithText("The end").assertIsDisplayed()

        endReached.value = false
        isLoadingMore.value = true
        waitForIdle()
        items.value = emptyList()
        isLoadingMore.value = false
        waitForIdle()

        loadMoreCalls shouldBe 0
    }

    @Test
    fun aLoadMoreError_stopsAsking_andRetryAsksAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        error.value = UiText.Dynamic("No internet")
        show()
        waitForIdle()

        onNodeWithText("No internet").assertIsDisplayed()
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        loadMoreCalls shouldBe 0
        retries shouldBe 1
    }

    @Test
    fun clearingTheError_letsTheListAskAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        error.value = UiText.Dynamic("No internet")
        show()
        waitForIdle()

        error.value = null
        waitForIdle()

        loadMoreCalls shouldBe 1
    }
}