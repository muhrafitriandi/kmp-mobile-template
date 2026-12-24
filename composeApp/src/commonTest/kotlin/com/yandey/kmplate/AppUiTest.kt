package com.yandey.kmplate

// sample:file articles (remove-samples.sh deletes this file with the samples it drives)

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.testing.ui.WindowOfSize
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.core.testing.ui.waitPastTheDoubleTapGuard
import com.yandey.kmplate.core.testing.ui.withoutPlatformAccessibilityChecks
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import com.yandey.kmplate.feature.registration.testing.FakeProfileRepository
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The whole app with the real Koin graph, navigation and screens; only the repositories and `AppInfo` are fakes
 * ([startAppTestKoin]), so nothing leaves the device and nothing needs a `Context` (no DataStore file, no PackageManager). Runs on a device
 * (`connectedAndroidDeviceTest`) and the iOS simulator, never on the host JVM (`*UiTest`).
 */
@OptIn(ExperimentalTestApi::class)
class AppUiTest {
    private val repository = FakeArticleRepository(
        listOf(anArticle(id = 1, title = "Starship clears its 12th flight"), anArticle(id = 2, title = "Europa Clipper sends first images")),
    )

    @BeforeTest
    fun startKoin() {
        startAppTestKoin(fakeRepositoriesModule(repository, FakeProfileRepository()))
    }

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun app_startsOnTheArticleList_andOpensAnArticle() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { App() }

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed().performClick()

        // The detail shows the article's summary, which the list doesn't.
        onNodeWithText("Summary of article 1").assertIsDisplayed()
    }

    @Test
    fun theSettingsAction_opensAnotherFeature_andBackReturns() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { App() }

        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Settings").performClick()
        onNodeWithText("Appearance").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    @Test
    fun theFormSampleAction_opensTheRegistrationForm_andBackReturns() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { App() }

        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Form validation sample").performClick()
        onNodeWithText("Confirm password").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    @Test
    fun thePickedCountry_comesBackToTheForm_andFillsItsField() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { App() }
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Form validation sample").performClick()
        onNodeWithText("Confirm password").assertExists()

        // The form has just opened: a tap that opens the next screen comes after the navigator's double-tap guard.
        waitPastTheDoubleTapGuard()
        onNodeWithText("Country").performScrollTo().performClick()
        onNodeWithText("Choose your country").assertIsDisplayed()
        onNodeWithText("Japan").performClick()

        // Back on the form, with the picker's choice in the field.
        onNodeWithText("Confirm password").assertExists()
        onNodeWithText("Japan").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun twoRowsTappedInOneFrame_openOneDetailScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { App() }
        onNodeWithText("Europa Clipper sends first images").assertIsDisplayed()

        // No frame between the taps: both rows are still on screen for the second tap. The accessibility checks would
        // let a frame pass before the second tap, so they are off for these two taps only.
        withoutPlatformAccessibilityChecks {
            mainClock.autoAdvance = false
            onNodeWithText("Starship clears its 12th flight").performClick()
            onNodeWithText("Europa Clipper sends first images").performClick()
            mainClock.autoAdvance = true
        }

        onNodeWithText("Summary of article 1").assertIsDisplayed()
        onNodeWithText("Summary of article 2").assertDoesNotExist()
    }

    @Test
    fun onATablet_theListAndTheArticleAreSideBySide_theSelectionOutlivesARotation_andBackClosesTheArticle() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var window by mutableStateOf(TabletLandscape)
        setShellContent { WindowOfSize(window) { App() } }
        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
        onNodeWithText("Select an article").assertIsDisplayed()

        onNodeWithText("Starship clears its 12th flight").performClick()
        onNodeWithText("Summary of article 1").assertIsDisplayed()
        onNodeWithText("Europa Clipper sends first images").assertIsDisplayed()

        // Another article takes the open one's place beside the list.
        waitPastTheDoubleTapGuard()
        onNodeWithText("Europa Clipper sends first images").performClick()
        onNodeWithText("Summary of article 2").assertIsDisplayed()
        onNodeWithText("Summary of article 1").assertDoesNotExist()

        // Turned to portrait the article covers the list, and back in landscape both are there again.
        window = TabletPortrait
        onNodeWithText("Summary of article 2").assertIsDisplayed()
        onNodeWithText("Starship clears its 12th flight").assertDoesNotExist()
        window = TabletLandscape
        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
        onNodeWithText("Summary of article 2").assertIsDisplayed()

        // Back closes the article, not the list.
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("Select an article").assertIsDisplayed()
        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    @Test
    fun onATablet_theOnlineList_isBesideItsArticleToo_andBackClosesTheArticleFirst() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        repository.server += listOf(anArticle(id = 11, title = "Straight from the server"), anArticle(id = 12, title = "Never stored"))
        setShellContent { WindowOfSize(TabletLandscape) { App() } }
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Online paging sample").performClick()
        onNodeWithText("Select an article").assertIsDisplayed()

        waitPastTheDoubleTapGuard()
        onNodeWithText("Straight from the server").performClick()
        onNodeWithText("Summary of article 11").assertIsDisplayed()
        onNodeWithText("Never stored").assertIsDisplayed()

        waitPastTheDoubleTapGuard()
        onNodeWithText("Never stored").performClick()
        onNodeWithText("Summary of article 12").assertIsDisplayed()
        onNodeWithText("Summary of article 11").assertDoesNotExist()

        // Each pane has its own Back: the article's (the last one) closes the article, then the list's leaves the list.
        onAllNodesWithContentDescription("Back").onLast().performClick()
        onNodeWithText("Select an article").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    private companion object {
        val TabletLandscape = DpSize(1280.dp, 800.dp)
        val TabletPortrait = DpSize(800.dp, 1280.dp)
    }
}

private fun fakeRepositoriesModule(articles: ArticleRepository, profiles: ProfileRepository) = module {
    single<ArticleRepository> { articles }
    single<ProfileRepository> { profiles }
}