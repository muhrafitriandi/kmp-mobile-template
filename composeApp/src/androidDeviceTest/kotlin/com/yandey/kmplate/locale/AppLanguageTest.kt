package com.yandey.kmplate.locale

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.network.header.AcceptLanguageHeaderProvider
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.di.startKoinGraph
import com.yandey.kmplate.startup.LaunchGate
import com.yandey.kmplate.testEnvironment
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.stopKoin
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/**
 * The language the user picks in the app, while the phone stays in English (ADR 0039). Android 13 keeps it for the app,
 * before that the app does: these tests hold on both.
 */
class AppLanguageTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    /** Before the first screen, as in the app: it follows the process's activities from then on. */
    @BeforeTest
    fun startTheApp() = runBlocking {
        followThePhoneAgain()
        app.awaitStored(null) // an earlier test's choice may still be on its way to the file
    }

    @AfterTest
    fun followThePhoneAgain() = select(null)

    private fun select(language: AppLanguage?) = instrumentation.runOnMainSync { app.language.select(language) }

    private suspend fun written() = listOf(
        getString(Res.string.integrity_developer_title),
        LocaleFormat.date(LocalDate(2026, 12, 3)),
        AcceptLanguageHeaderProvider().provide().second,
        app.language.language.value.code,
    )

    /** The language of the activity on screen, and what it shows. */
    private fun ActivityScenario<LanguageTestActivity>.shown(): Pair<String, String> {
        lateinit var shown: Pair<String, String>
        onActivity { shown = it.resources.configuration.locales[0].toLanguageTag() to it.text }
        return shown
    }

    private fun ActivityScenario<LanguageTestActivity>.activity(): LanguageTestActivity {
        lateinit var activity: LanguageTestActivity
        onActivity { activity = it }
        return activity
    }

    @Test
    fun textsDatesAndTheLanguageSentToTheServer_changeTogether() = runBlocking<Unit> {
        select(AppLanguage.INDONESIAN)
        eventually(LIMIT) { written() shouldBe listOf("Opsi developer aktif", "3 Des 2026", "id", "id") }

        select(AppLanguage.ENGLISH)
        eventually(LIMIT) { written() shouldBe listOf("Developer options are on", "Dec 3, 2026", "en-US", "en") }
    }

    @Test
    fun theOpenScreen_changesInPlace_andKeepsTheLanguageWhenItIsTurned() = runBlocking<Unit> {
        ActivityScenario.launch(LanguageTestActivity::class.java).use { screen ->
            eventually(LIMIT) { screen.shown() shouldBe ("en-US" to "Developer options are on") }
            val opened = screen.activity()

            select(AppLanguage.INDONESIAN)
            eventually(LIMIT) { screen.shown() shouldBe ("id" to "Opsi developer aktif") }
            // Another activity would mean a black screen in between.
            screen.activity() shouldBeSameInstanceAs opened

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
    fun theSystemBars_keepTheAppsTheme_whenTheLanguageChanges() = runBlocking<Unit> {
        ActivityScenario.launch(LanguageTestActivity::class.java).use { screen ->
            val before = eventually(LIMIT) { screen.bars().also { it.light shouldBe it.phoneIsDark } }

            listOf(AppLanguage.INDONESIAN to "id", AppLanguage.ENGLISH to "en-US").forEach { (language, tag) ->
                select(language)
                eventually(LIMIT) { screen.shown().first shouldBe tag }
                instrumentation.waitForIdleSync()
                screen.bars() shouldBe before
            }
        }
    }

    /** How the bars are drawn: dark icons for a light app ([light]), and Android's veil behind the navigation buttons. */
    private data class Bars(
        val phoneIsDark: Boolean,
        val light: Boolean,
        val lightNavigation: Boolean,
        val veil: Boolean,
    )

    private fun ActivityScenario<LanguageTestActivity>.bars(): Bars {
        lateinit var bars: Bars
        onActivity {
            val controller = WindowCompat.getInsetsController(it.window, it.window.decorView)
            bars = Bars(
                phoneIsDark = it.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES,
                light = controller.isAppearanceLightStatusBars,
                lightNavigation = controller.isAppearanceLightNavigationBars,
                veil = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && it.window.isNavigationBarContrastEnforced,
            )
        }
        return bars
    }

    @Test
    fun theLanguageSentToTheServer_isTheNewOne_asSoonAsTheChoiceIsKnown() = runBlocking<Unit> {
        // A repository that loads again for a new language sends its request at once.
        select(AppLanguage.INDONESIAN)
        app.language.language.value shouldBe AppLanguage.INDONESIAN
        AcceptLanguageHeaderProvider().provide().second shouldBe "id"
    }

    @Test
    fun theChoice_isKeptForTheNextStart() = runBlocking<Unit> {
        select(AppLanguage.INDONESIAN)
        val before = app
        before.awaitStored("id")

        before.end()
        app = RunningApp()

        app.language.selected.value shouldBe AppLanguage.INDONESIAN
        ActivityScenario.launch(LanguageTestActivity::class.java).use { it.shown().first shouldStartWith "id" }
        // In a real restart the process is new and nothing of the earlier one follows the activities.
        instrumentation.runOnMainSync { before.language.select(null) }
    }

    /** What a start of the app creates: the graph, and the language it read before the first screen. */
    private class RunningApp {
        private val koin = startKoinGraph(testEnvironment) { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }
        private val scope = koin.get<ApplicationScope>()
        private val directories = koin.get<AppDirectories>()
        val language: LanguageSetting

        init {
            lateinit var setting: LanguageSetting
            InstrumentationRegistry.getInstrumentation().runOnMainSync { setting = koin.get() }
            language = setting
            val gate = koin.get<LaunchGate>()
            runBlocking { gate.isOpen.first { it } }
            stopKoin()
        }

        /** Before Android 13 the app writes the choice in the background; from then on the system has it at once. */
        suspend fun awaitStored(code: String?) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            val file = File(directories.file("platform_language.json"))
            eventually(LIMIT) {
                val stored = if (file.exists()) file.readText() else ""
                AppLanguage.entries.map { it.code }.firstOrNull { "\"$it\"" in stored } shouldBe code
            }
        }

        /** Closes the app's files: the next start opens them again. */
        suspend fun end() = scope.coroutineContext.job.cancelAndJoin()
    }

    private companion object {
        val LIMIT = 10.seconds

        /** One for all tests, as in the app, until a test starts it again. */
        var app = RunningApp()
    }
}