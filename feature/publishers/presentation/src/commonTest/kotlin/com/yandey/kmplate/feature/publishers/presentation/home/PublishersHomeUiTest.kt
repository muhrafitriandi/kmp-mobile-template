package com.yandey.kmplate.feature.publishers.presentation.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.publishers.presentation.model.PublisherUiModel
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.Res
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.publishers_home_empty_title
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class PublishersHomeUiTest {
    @Test
    fun theRows_areListed() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val rows = listOf(PublisherUiModel(1, "First"), PublisherUiModel(2, "Second"))
        setContent { AppTheme(dynamicColor = false) { PublishersHomeScreen(PublishersHomeUiState(publishers = LoadState.Content(rows)), onEvent = {}) } }

        onNodeWithText("First").assertIsDisplayed()
        onNodeWithText("Second").assertIsDisplayed()
    }

    @Test
    fun nothingListed_saysSo() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { PublishersHomeScreen(PublishersHomeUiState(publishers = LoadState.Empty), onEvent = {}) } }

        onNodeWithText(getString(Res.string.publishers_home_empty_title)).assertIsDisplayed()
    }

    @Test
    fun anError_offersRetry_whichRefreshes() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<PublishersHomeUiEvent>()
        val error = LoadState.Error(UiText.Dynamic("No connection"))
        setContent { AppTheme(dynamicColor = false) { PublishersHomeScreen(PublishersHomeUiState(publishers = error), onEvent = { events += it }) } }

        onNodeWithText("No connection").assertIsDisplayed()
        onNodeWithText("Retry").performClick() // StatefulContent's button; the test devices run in English

        events shouldBe listOf(PublishersHomeUiEvent.Refresh)
    }
}