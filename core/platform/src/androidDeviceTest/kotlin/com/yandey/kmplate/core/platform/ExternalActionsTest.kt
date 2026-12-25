package com.yandey.kmplate.core.platform

import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The Android contract: each action starts the intent another app expects, as a new task from the application
 * context. A blocking ActivityMonitor catches each intent, so no other app opens during the test.
 */
class ExternalActionsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val actions = ExternalActionsImpl(context)
    private val monitors = mutableListOf<Instrumentation.ActivityMonitor>()

    @AfterTest
    fun removeMonitors() = monitors.forEach(instrumentation::removeMonitor)

    /** Catches and blocks the next activity started for [action] with a [scheme] URI. */
    private fun monitor(action: String, scheme: String): Instrumentation.ActivityMonitor =
        instrumentation.addMonitor(IntentFilter(action).apply { addDataScheme(scheme) }, null, true).also { monitors += it }

    @Test
    fun openUrl_startsAViewIntentForTheUrl() {
        val monitor = monitor(Intent.ACTION_VIEW, "https")

        actions.openUrl(" https://example.com/a ") shouldBe Result.Success(Unit)

        monitor.hits shouldBe 1
    }

    @Test
    fun openUrl_refusesAnUnsupportedScheme_withoutStartingAnything() {
        val monitor = monitor(Intent.ACTION_VIEW, "file")

        actions.openUrl("file:///sdcard/secret.txt") shouldBe Result.Failure(ExternalActionError.UnsupportedUrl)

        monitor.hits shouldBe 0
    }

    @Test
    fun theIntents_carryWhatTheTargetAppReads() {
        val view = ExternalIntents.view("https://example.com")
        view.action shouldBe Intent.ACTION_VIEW
        view.data shouldBe Uri.parse("https://example.com")
        (view.flags and Intent.FLAG_ACTIVITY_NEW_TASK) shouldBe Intent.FLAG_ACTIVITY_NEW_TASK

        val chooser = ExternalIntents.shareText("Read this", subject = "An article")
        chooser.action shouldBe Intent.ACTION_CHOOSER
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        send.action shouldBe Intent.ACTION_SEND
        send.type shouldBe "text/plain"
        send.getStringExtra(Intent.EXTRA_TEXT) shouldBe "Read this"
        send.getStringExtra(Intent.EXTRA_SUBJECT) shouldBe "An article"
        ExternalIntents.shareText("Read this", subject = null).let {
            @Suppress("DEPRECATION")
            it.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!.hasExtra(Intent.EXTRA_SUBJECT) shouldBe false
        }

        val settings = ExternalIntents.appSettings(context.packageName)
        settings.action shouldBe Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        settings.data shouldBe Uri.fromParts("package", context.packageName, null)
    }

    @Test
    fun openLanguageSettings_startsThisAppsLanguagePage_whereAndroidHasOne() {
        val monitor = monitor(Settings.ACTION_APP_LOCALE_SETTINGS, "package")

        val opened = actions.openLanguageSettings()

        actions.hasLanguageSettings shouldBe (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        opened shouldBe if (actions.hasLanguageSettings) Result.Success(Unit) else Result.Failure(ExternalActionError.NoHandler)
        monitor.hits shouldBe if (actions.hasLanguageSettings) 1 else 0
    }

    @Test
    fun openAppSettings_startsThisAppsDetailsPage() {
        val monitor = monitor(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package")

        actions.openAppSettings() shouldBe Result.Success(Unit)

        monitor.hits shouldBe 1
    }
}