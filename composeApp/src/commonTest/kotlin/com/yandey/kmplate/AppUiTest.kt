package com.yandey.kmplate

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.di.initKoin
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import com.yandey.kmplate.feature.articles.testing.FakeArticleRepository
import com.yandey.kmplate.feature.articles.testing.anArticle
import org.koin.core.context.loadKoinModules
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The whole app with the real Koin graph, navigation and screens; only the articles repository is a fake, so nothing
 * leaves the device. Runs on a device (`connectedAndroidDeviceTest`) and the iOS simulator, never on the host JVM (`*UiTest`).
 */
@OptIn(ExperimentalTestApi::class)
class AppUiTest {
    private val repository = FakeArticleRepository(listOf(anArticle(id = 1, title = "Starship clears its 12th flight")))

    @BeforeTest
    fun startKoin() {
        initKoin()
        // Loaded after the app's modules, so it replaces ArticleRepositoryImpl.
        loadKoinModules(fakeArticlesModule(repository))
    }

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun app_startsOnTheArticleList_andOpensAnArticle() = runComposeUiTest {
        setContent { App() }

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed().performClick()

        // The detail shows the article's summary, which the list doesn't.
        onNodeWithText("Summary of article 1").assertIsDisplayed()
    }
}

private fun fakeArticlesModule(repository: ArticleRepository) = module { single<ArticleRepository> { repository } }