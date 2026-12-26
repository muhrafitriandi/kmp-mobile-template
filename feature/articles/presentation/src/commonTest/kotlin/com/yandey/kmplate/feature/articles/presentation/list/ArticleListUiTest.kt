package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.paging.PagingState
import com.yandey.kmplate.core.presentation.search.SearchState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_background_tasks
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_end
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_form_sample
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_more
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_settings
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_search_empty_title
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** Each list state and its events, on a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ArticleListUiTest {
    private fun article(id: Long) = ArticleUiModel(id, "Article $id", "Summary $id", null, "NASA", LocalDate(2026, 12, 3), "https://example.com/$id")

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Content") { ArticleListContentPreview() }
            sample("Loading") { ArticleListLoadingPreview() }
            sample("Empty") { ArticleListEmptyPreview() }
            sample("End") { ArticleListEndPreview() }
            sample("Load more error") { ArticleListLoadMoreErrorPreview() }
            sample("Error") { ArticleListErrorPreview() }
            sample("Searching") { ArticleListSearchingPreview() }
        }
    }

    @Test
    fun articles_areListed_andAClickOpensOne() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleListScreen(
                    ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1), article(2))))),
                    onEvent = { events += it },
                )
            }
        }

        onAllNodesWithText("NASA · ${LocaleFormat.date(LocalDate(2026, 12, 3))}", useUnmergedTree = true).assertCountEquals(2)
        onNodeWithText("Article 2").performClick()

        events.last() shouldBe ArticleListUiEvent.ArticleClicked(2)
    }

    @Test
    fun theOverflowMenu_opens_andEachItemSendsItsEvent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        var state by mutableStateOf(ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1))))))
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(state, onEvent = { events += it }) } }

        onNodeWithContentDescription(getString(Res.string.articles_list_more)).performClick()
        events.last() shouldBe ArticleListUiEvent.MenuClicked

        state = state.copy(menuOpen = true)
        onNodeWithText(getString(Res.string.articles_list_settings)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.articles_list_form_sample)).performClick()

        events.last() shouldBe ArticleListUiEvent.MenuItemClicked(ArticleListMenuItem.FORM)

        onNodeWithText(getString(Res.string.articles_list_background_tasks)).performClick()
        events.last() shouldBe ArticleListUiEvent.MenuItemClicked(ArticleListMenuItem.BACKGROUND_TASKS)
    }

    @Test
    fun aShortList_asksForMore() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleListScreen(
                    ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1))))),
                    onEvent = { events += it },
                )
            }
        }

        waitForIdle()

        events shouldBe listOf(ArticleListUiEvent.LoadMore)
    }

    @Test
    fun theFirstLoad_showsPlaceholders() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false // the shimmer animates forever
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(ArticleListUiState(articles = PagingState(isRefreshing = true)), onEvent = {}) } }

        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun beforeTheCacheHasAnswered_noPlaceholdersAreShown() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(ArticleListUiState(), onEvent = {}) } }

        onNodeWithContentDescription("Loading").assertDoesNotExist()
    }

    @Test
    fun aRefreshOverArticles_showsAnIndicator_onlyWhenTheUserPulled() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false // the indicator turns forever
        val listed = ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1))), endReached = true, isRefreshing = true))
        var state by mutableStateOf(listed)
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(state, onEvent = {}) } }
        val indicator = SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)

        mainClock.advanceTimeBy(ANIMATION_MILLIS)
        onNode(indicator).assertDoesNotExist()

        state = listed.copy(articles = listed.articles.copy(isPullRefreshing = true))
        mainClock.advanceTimeBy(ANIMATION_MILLIS)
        onNode(indicator).assertExists()
    }

    @Test
    fun anError_fillsTheScreen_andRetryRefreshes() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleListScreen(ArticleListUiState(articles = PagingState(items = LoadState.Error(UiText.Dynamic("No internet connection")))), onEvent = { events += it })
            }
        }

        onNodeWithText("No internet connection").assertIsDisplayed()
        onNodeWithText(getString(Res.string.articles_list_retry)).performClick()

        events shouldBe listOf(ArticleListUiEvent.Refresh)
    }

    @Test
    fun nothingToShow_saysSo() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(ArticleListUiState(articles = PagingState(items = LoadState.Empty)), onEvent = {}) } }

        onNodeWithText(getString(Res.string.articles_list_empty_title)).assertIsDisplayed()
    }

    @Test
    fun theEndOfTheFeed_saysHowManyArticlesThereAre() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleListScreen(ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1), article(2))), endReached = true)), onEvent = {})
            }
        }

        onNodeWithText(getPluralString(Res.plurals.articles_list_end, 2, 2)).assertIsDisplayed()
    }

    @Test
    fun aFailedPage_offersARetry_inTheFooter() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        val state = ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1))), loadMoreError = UiText.Dynamic("No internet connection")))
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(state, onEvent = { events += it }) } }

        onNodeWithText("No internet connection").assertIsDisplayed()
        onNodeWithText(getString(Res.string.articles_list_retry)).performClick()

        events shouldBe listOf(ArticleListUiEvent.LoadMore)
    }

    private fun searching(results: LoadState<List<ArticleUiModel>>) =
        ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1)))), search = SearchState(query = "mars", results = results))

    @Test
    fun aSearch_showsItsResults_inPlaceOfTheFeed_andAClickOpensOne() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(searching(LoadState.Content(listOf(article(7)))), onEvent = { events += it }) } }

        onNodeWithText("mars").assertIsDisplayed()
        onNodeWithText("Article 1").assertDoesNotExist()
        onNodeWithText("Article 7").performClick()

        events.last() shouldBe ArticleListUiEvent.ArticleClicked(7)
    }

    @Test
    fun aSearch_whileItsFirstPageLoads_showsPlaceholders() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false // the shimmer animates forever
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(searching(LoadState.Loading), onEvent = {}) } }

        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun aSearchWithNoMatches_saysSo() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { ArticleListScreen(searching(LoadState.Empty), onEvent = {}) } }

        onNodeWithText(getString(Res.string.articles_search_empty_title)).assertIsDisplayed()
    }

    @Test
    fun aFailedSearch_fillsTheResults_andRetrySearchesAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) { ArticleListScreen(searching(LoadState.Error(UiText.Dynamic("No internet connection"))), onEvent = { events += it }) }
        }

        onNodeWithText("No internet connection").assertIsDisplayed()
        onNodeWithText(getString(Res.string.articles_list_retry)).performClick()

        events shouldBe listOf(ArticleListUiEvent.RetrySearch)
    }

    private companion object {
        /** Longer than the indicator takes to come in. */
        const val ANIMATION_MILLIS = 1_000L
    }
}