package com.yandey.kmplate.feature.webpages.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackNothingPreview
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackRatedPreview
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackScreen
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackUiEvent
import com.yandey.kmplate.feature.webpages.presentation.feedback.FeedbackUiState
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_clear
import com.yandey.kmplate.feature.webpages.presentation.home.WebpagesHomePreview
import com.yandey.kmplate.feature.webpages.presentation.site.SiteNotAllowedPreview
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** The native part of the screens, on a device and the iOS simulator. The page itself: `FeedbackPageUiTest`. */
@OptIn(ExperimentalTestApi::class)
class WebpagesUiTest {
    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Home") { WebpagesHomePreview() }
            sample("Site not allowed") { SiteNotAllowedPreview() }
            sample("Rated") { FeedbackRatedPreview() }
            sample("Not rated") { FeedbackNothingPreview() }
            sample("Failed") { PageFailedPreview() }
        }
    }

    @Test
    fun aRating_canBeCleared() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<FeedbackUiEvent>()
        setContent { AppTheme(dynamicColor = false) { FeedbackScreen(FeedbackUiState(stars = 3), onEvent = { events += it }, page = {}) } }

        onNodeWithText(getString(Res.string.webpages_feedback_clear)).performClick()

        events shouldBe listOf(FeedbackUiEvent.ClearClicked)
    }
}