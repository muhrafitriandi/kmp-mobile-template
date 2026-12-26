package com.yandey.kmplate.locale

import android.content.pm.ActivityInfo
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.network.header.AcceptLanguageHeaderProvider
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.di.startKoinGraph
import com.yandey.kmplate.testEnvironment
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/**
 * The language the user picks in the app, while the phone stays in English (ADR 0039). Android 13 keeps it for the app,
 * before that the app does: these tests hold on both.
 */
class AppLanguageTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @AfterTest
    fun followThePhoneAgain() = select(null)

    private fun select(code: String?) = instrumentation.runOnMainSync { language.select(code) }

    private suspend fun written() = listOf(
        getString(Res.string.integrity_developer_title),
        LocaleFormat.date(LocalDate(2026, 12, 3)),
        AcceptLanguageHeaderProvider().provide().second,
    )

    /** The language of the activity on screen, and what it shows. */
    private fun ActivityScenario<LanguageTestActivity>.shown(): Pair<String, String> {
        moveToState(Lifecycle.State.RESUMED)
        var text = ""
        onActivity {
            it.setContent {
                stringResource(Res.string.integrity_developer_title).let { title ->
                    Text(title)
                    text = title
                }
            }
        }
        instrumentation.waitForIdleSync()
        var language = ""
        onActivity { language = it.resources.configuration.locales[0].toLanguageTag() }
        return language to text
    }

    @Test
    fun textsDatesAndTheLanguageSentToTheServer_changeTogether() = runBlocking<Unit> {
        select("id")
        eventually(LIMIT) { written() shouldBe listOf("Opsi developer aktif", "3 Des 2026", "id") }

        select("en")
        eventually(LIMIT) { written() shouldBe listOf("Developer options are on", "Dec 3, 2026", "en-US") }
    }

    @Test
    fun theOpenScreen_changesToo_andKeepsTheLanguageWhenItIsTurned() = runBlocking<Unit> {
        ActivityScenario.launch(LanguageTestActivity::class.java).use { screen ->
            eventually(LIMIT) { screen.shown() shouldBe ("en-US" to "Developer options are on") }

            select("id")
            eventually(LIMIT) { screen.shown() shouldBe ("id" to "Opsi developer aktif") }

            screen.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            eventually(LIMIT) {
                screen.onActivity { (it.resources.configuration.screenWidthDp > it.resources.configuration.screenHeightDp) shouldBe true }
                screen.shown() shouldBe ("id" to "Opsi developer aktif")
                written().first() shouldBe "Opsi developer aktif"
            }

            select(null)
            eventually(LIMIT) { screen.shown() shouldBe ("en-US" to "Developer options are on") }
        }
    }

    @Test
    fun theChoice_isKeptForTheNextStart() = runBlocking<Unit> {
        select("id")

        lateinit var afterRestart: LanguageSetting
        instrumentation.runOnMainSync { afterRestart = languageSetting() }

        afterRestart.selected.value shouldBe "id"
        ActivityScenario.launch(LanguageTestActivity::class.java).use { it.shown().first shouldStartWith "id" }
        // It follows the process's activities from now on, as the shared one does.
        instrumentation.runOnMainSync { afterRestart.select(null) }
    }

    private companion object {
        val LIMIT = 10.seconds

        /** The app's own binding, as each start of the app creates it. */
        fun languageSetting(): LanguageSetting {
            val koin = startKoinGraph(testEnvironment) { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }
            return koin.get<LanguageSetting>().also { stopKoin() }
        }

        /** One for all tests, as in the app: it follows the process's activities. */
        val language: LanguageSetting by lazy(::languageSetting)
    }
}