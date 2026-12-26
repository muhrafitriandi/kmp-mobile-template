package com.yandey.kmplate.feature.articles.presentation.online

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.paging.PagingState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class OnlineArticlesUiTest {
    private val article = ArticleUiModel(1, "Article 1", "Summary 1", null, "NASA", LocalDate(2026, 12, 3), "https://example.com/1")

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Content") { OnlineArticlesContentPreview() }
            sample("Loading") { OnlineArticlesLoadingPreview() }
            sample("Offline") { OnlineArticlesOfflinePreview() }
        }
    }

    @Test
    fun aShortList_asksForTheNextPage_andAClickOpensAnArticle() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<OnlineArticlesUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                OnlineArticlesScreen(OnlineArticlesUiState(PagingState(LoadState.Content(listOf(article)))), onEvent = { events += it })
            }
        }

        onNodeWithText("Article 1").performClick()

        events shouldBe listOf(OnlineArticlesUiEvent.LoadMore, OnlineArticlesUiEvent.ArticleClicked(1))
    }

    @Test
    fun offline_theErrorFillsTheScreen_andRetryLoadsAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<OnlineArticlesUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                OnlineArticlesScreen(OnlineArticlesUiState(PagingState(LoadState.Error(UiText.Dynamic("No internet connection")))), onEvent = { events += it })
            }
        }

        onNodeWithText("Retry").performClick()

        events shouldBe listOf(OnlineArticlesUiEvent.Refresh)
    }
}