package com.yandey.kmplate

// sample:file articles (remove-samples.sh deletes this file with the samples it drives)

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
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
        setContent { App() }

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed().performClick()

        // The detail shows the article's summary, which the list doesn't.
        onNodeWithText("Summary of article 1").assertIsDisplayed()
    }

    @Test
    fun theSettingsAction_opensAnotherFeature_andBackReturns() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { App() }

        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Settings").performClick()
        onNodeWithText("Appearance").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    @Test
    fun theFormSampleAction_opensTheRegistrationForm_andBackReturns() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { App() }

        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Form validation sample").performClick()
        onNodeWithText("Confirm password").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed()
    }

    @Test
    fun twoRowsTappedInOneFrame_openOneDetailScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { App() }
        onNodeWithText("Europa Clipper sends first images").assertIsDisplayed()

        // No frame between the taps: both rows are still on screen for the second tap. The accessibility checks would
        // let a frame pass before the second tap, so they are off for these two taps only.
        withoutPlatformAccessibilityChecks {
            mainClock.autoAdvance = false
            onNodeWithText("Starship clears its 12th flight").performClick()
            onNodeWithText("Europa Clipper sends first images").performClick()
            mainClock.autoAdvance = true
        }

        // The taps reach the ViewModel, and its effect the navigator, on the real main thread, outside Compose's clock, so the
        // finder can run while NavDisplay has composed the detail but not yet placed it. Wait until it is on screen: had the
        // second tap pushed article 2 over it, article 1 would never be displayed and this would time out.
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText("Summary of article 1").fetchSemanticsNodes().isNotEmpty() && onNodeWithText("Summary of article 1").isDisplayed()
        }
        onNodeWithText("Summary of article 1").assertIsDisplayed()
        onNodeWithText("Summary of article 2").assertDoesNotExist()
    }
}

private fun fakeRepositoriesModule(articles: ArticleRepository, profiles: ProfileRepository) = module {
    single<ArticleRepository> { articles }
    single<ProfileRepository> { profiles }
}