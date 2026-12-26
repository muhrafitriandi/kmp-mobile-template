package com.yandey.kmplate.locale

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.App
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.network.header.AcceptLanguageHeaderProvider
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.di.startKoinGraph
import com.yandey.kmplate.offlineDataModule
import com.yandey.kmplate.setShellContent
import com.yandey.kmplate.startAppTestKoin
import com.yandey.kmplate.testEnvironment
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test

/** The language the user picks in the app, on the real `AppleLanguages`, while the simulator stays in English (ADR 0039). */
@OptIn(ExperimentalTestApi::class)
class AppLanguageUiTest {
    private val language = languageSetting()

    /** The app's own binding, as each start of the app creates it. */
    private fun languageSetting(): LanguageSetting = startKoinGraph(testEnvironment).get<LanguageSetting>().also { stopKoin() }

    @AfterTest
    fun followThePhoneAgain() = language.select(null)

    @Test
    fun textsAndDates_changeOnTheOpenScreen_whichKeepsItsState() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            val selected by language.selected.collectAsState()
            InLanguage(selected) {
                var taps by remember { mutableIntStateOf(0) }
                Column {
                    TextButton(onClick = { taps++ }) { Text("Taps: $taps") }
                    Text(stringResource(Res.string.integrity_developer_title))
                    Text(LocaleFormat.date(LocalDate(2026, 12, 3)))
                }
            }
        }
        onNodeWithText("Developer options are on").assertIsDisplayed()
        onNodeWithText("Taps: 0").performClick()

        language.select(AppLanguage.INDONESIAN)

        onNodeWithText("Opsi developer aktif").assertIsDisplayed()
        onNodeWithText("3 Des 2026").assertIsDisplayed()
        onNodeWithText("Taps: 1").assertIsDisplayed()

        language.select(null)

        onNodeWithText("Developer options are on").assertIsDisplayed()
        onNodeWithText("Dec 3, 2026").assertIsDisplayed()
    }

    @Test
    fun theLanguageSentToTheServer_changesToo_andTheChoiceIsKeptForTheNextStart() = runTest {
        language.select(AppLanguage.INDONESIAN)

        AcceptLanguageHeaderProvider().provide().second shouldBe "id"
        language.language.value shouldBe AppLanguage.INDONESIAN
        languageSetting().selected.value shouldBe AppLanguage.INDONESIAN
    }

    // sample:start articles settings
    @Test
    fun inTheSettings_aNewLanguage_changesTheScreenTheUserIsOn() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        startAppTestKoin(offlineDataModule(), module { single<LanguageSetting> { language } })
        try {
            setShellContent { App() }
            onNodeWithContentDescription("More options").performClick()
            onNodeWithText("Settings").performClick()
            onNodeWithText("App language").performClick()
            onNode(hasText("Bahasa Indonesia") and isSelectable()).performClick()

            onNodeWithText("Tampilan").assertIsDisplayed()
            onNodeWithText("Bahasa aplikasi").assertIsDisplayed()
            onNodeWithContentDescription("Kembali").performClick()

            onNodeWithContentDescription("Opsi lainnya").assertIsDisplayed()
        } finally {
            stopKoin()
        }
    }
    // sample:end
}