package com.yandey.kmplate.core.platform

import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.file.HandedFileProvider
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The Android contract: each action starts the intent another app expects, as a new task from the application
 * context. A blocking ActivityMonitor catches each intent, so no other app opens during the test.
 */
class ExternalActionsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val actions = ExternalActionsImpl(context, TestAppDispatchers(Dispatchers.Default))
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

    /** A file as a download leaves it: its name isn't in its path. */
    private fun downloaded(name: String): LocalFile {
        val file = File(context.cacheDir, "downloads/1_a").apply {
            parentFile?.mkdirs()
            writeText("hello")
        }
        return LocalFile(file.path, name, "application/pdf", sizeBytes = 5)
    }

    @Test
    fun aFile_isOpenedByItsType_andOnlyTheChosenAppMayReadIt() = runTest {
        val monitor = instrumentation.addMonitor(IntentFilter(Intent.ACTION_VIEW, "application/pdf").apply { addDataScheme("content") }, null, true).also { monitors += it }

        actions.openFile(downloaded("report.pdf")) shouldBe Result.Success(Unit)

        monitor.hits shouldBe 1
        val view = ExternalIntents.viewFile(HandedFileProvider.addressOf(context, downloaded("report.pdf")), "application/pdf")
        (view.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) shouldBe Intent.FLAG_GRANT_READ_URI_PERMISSION
        (view.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION) shouldBe 0
    }

    @Test
    fun aSharedFile_reachesTheChooser_withThePermissionToReadIt() {
        val address = HandedFileProvider.addressOf(context, downloaded("report.pdf"))

        val chooser = ExternalIntents.shareFile(address, "application/pdf")

        chooser.action shouldBe Intent.ACTION_CHOOSER
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        send.type shouldBe "application/pdf"
        @Suppress("DEPRECATION")
        send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) shouldBe address
        send.clipData?.getItemAt(0)?.uri shouldBe address
        (send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) shouldBe Intent.FLAG_GRANT_READ_URI_PERMISSION
    }

    @Test
    fun aFileThatIsGone_isATypedError() = runTest {
        val gone = LocalFile("${context.cacheDir}/downloads/gone", "report.pdf", "application/pdf", sizeBytes = 5)

        actions.openFile(gone) shouldBe Result.Failure(ExternalActionError.FileGone)
        actions.shareFile(gone) shouldBe Result.Failure(ExternalActionError.FileGone)
    }

    @Test
    fun openAppSettings_startsThisAppsDetailsPage() {
        val monitor = monitor(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package")

        actions.openAppSettings() shouldBe Result.Success(Unit)

        monitor.hits shouldBe 1
    }

    /** Asked through the shell: an app isn't told about every other app. */
    @Test
    fun everySettingsPage_existsOnThisAndroidVersion() = SystemSettingsPage.entries.forEach { page ->
        val command = "cmd package resolve-activity --brief -a ${ExternalIntents.systemSettings(page).action}"
        val answer = ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.reader().readText() }

        withClue("$page: $answer") { answer.contains("com.android.settings/") shouldBe true }
    }
}