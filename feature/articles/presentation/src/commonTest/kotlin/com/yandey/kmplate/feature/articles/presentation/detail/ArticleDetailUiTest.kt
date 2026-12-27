package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_back
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_share
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_cancel
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_download
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_open
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_share
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ArticleDetailUiTest {
    private val article = ArticleUiModel(7, "Starship clears its 12th flight", "The booster was caught again.", null, "SpaceNews", LocalDate(2026, 12, 3), "https://example.com/7")

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Article detail content") { ArticleDetailContentPreview() }
            sample("Article detail downloading") { ArticleDetailDownloadingPreview() }
            sample("Article detail downloaded") { ArticleDetailDownloadedPreview() }
            sample("Article detail loading") { ArticleDetailLoadingPreview() }
            sample("Article detail error") { ArticleDetailErrorPreview() }
            sample("Article detail not found") { ArticleDetailNotFoundPreview() }
            sample("No article selected") { NoArticleSelectedPreview() }
        }
    }

    @Test
    fun theArticle_isShown_withItsActions() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleDetailUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Content(article)), onEvent = { events += it }) } }

        onNodeWithText("The booster was caught again.").assertIsDisplayed()
        onNodeWithText("Read on SpaceNews").performClick()
        onNodeWithContentDescription(getString(Res.string.articles_detail_share)).performClick()
        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()

        events shouldBe listOf(ArticleDetailUiEvent.ReadOnSite, ArticleDetailUiEvent.Share, ArticleDetailUiEvent.Back)
    }

    @Test
    fun aPicture_isDownloadedCancelledOpenedAndShared() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleDetailUiEvent>()
        val withPicture = LoadState.Content(article.copy(imageUrl = "https://example.com/starship.jpg"))
        var picture by mutableStateOf<PictureDownload>(PictureDownload.None)
        setContent { AppTheme(dynamicColor = false) { ArticleDetailScreen(ArticleDetailUiState(withPicture, picture = picture), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.articles_picture_download)).performScrollTo().performClick()
        picture = PictureDownload.Running(progress = 0.4f)
        onNodeWithText(getString(Res.string.articles_picture_cancel)).performScrollTo().performClick()
        picture = PictureDownload.Done(LocalFile(path = "", name = "starship.jpg", mimeType = "image/jpeg", sizeBytes = 1_800_000))
        onNodeWithText(getString(Res.string.articles_picture_open)).performScrollTo().performClick()
        onNodeWithText(getString(Res.string.articles_picture_share)).performScrollTo().performClick()

        events shouldBe
            listOf(ArticleDetailUiEvent.DownloadPicture, ArticleDetailUiEvent.CancelDownload, ArticleDetailUiEvent.OpenPicture, ArticleDetailUiEvent.SharePicture)
    }

    @Test
    fun aMissingArticle_saysSo_andOffersBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleDetailUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Empty), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.articles_detail_not_found_title)).assertIsDisplayed()
        onNodeWithContentDescription(getString(Res.string.articles_detail_share)).assertDoesNotExist()
        onNodeWithText(getString(Res.string.articles_detail_not_found_back)).performClick()

        events shouldBe listOf(ArticleDetailUiEvent.Back)
    }

    @Test
    fun anArticleLoadingFromTheServer_showsItsSkeleton() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false // the shimmer animates forever
        setContent { AppTheme(dynamicColor = false) { ArticleDetailScreen(ArticleDetailUiState(isRefreshing = true), onEvent = {}) } }

        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun aFailureWithNothingCached_offersRetry() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleDetailUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Error(UiText.Dynamic("No internet connection"))), onEvent = { events += it })
            }
        }

        onNodeWithText("No internet connection").assertIsDisplayed()
        onNodeWithText("Retry").performClick() // StatefulContent's button; the test devices run in English

        events shouldBe listOf(ArticleDetailUiEvent.Retry)
    }
}