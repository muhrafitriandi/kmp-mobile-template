package com.yandey.kmplate.feature.reports.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.presentation.details.ReportDetailsPreview
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_next
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_idea
import com.yandey.kmplate.feature.reports.presentation.review.ReportReviewPreview
import com.yandey.kmplate.feature.reports.presentation.topic.ReportTopicPreview
import com.yandey.kmplate.feature.reports.presentation.topic.ReportTopicScreen
import com.yandey.kmplate.feature.reports.presentation.topic.ReportTopicUiEvent
import com.yandey.kmplate.feature.reports.presentation.topic.ReportTopicUiState
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ReportsUiTest {
    @Test
    fun everyStep_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Topic") { ReportTopicPreview() }
            sample("Details") { ReportDetailsPreview() }
            sample("Review") { ReportReviewPreview() }
        }
    }

    @Test
    fun theFirstStep_needsATopic() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ReportTopicUiEvent>()
        setContent { AppTheme(dynamicColor = false) { ReportTopicScreen(ReportTopicUiState(), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.reports_next)).assertIsNotEnabled()
        onNodeWithText(getString(Res.string.reports_topic_idea)).performClick()

        events shouldBe listOf(ReportTopicUiEvent.TopicPicked(ReportTopic.IDEA))
    }
}