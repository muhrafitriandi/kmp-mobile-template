package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.file.HandedFiles
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSURL
import platform.UIKit.UIApplicationOpenSettingsURLString
import kotlin.test.Test
import kotlin.time.Clock

/**
 * The iOS contract parts a test host can check: no UIApplication runs in a simulator test, so nothing is opened or
 * presented; the URL checks happen before UIKit is touched.
 */
class ExternalActionsSimulatorTest {
    private val actions = ExternalActionsImpl(HandedFiles(Clock.System), TestAppDispatchers(Dispatchers.Default))

    @Test
    fun anUnsupportedUrl_isRefusedBeforeUIKit() {
        actions.openUrl("file:///private/var/mobile/secret") shouldBe Result.Failure(ExternalActionError.UnsupportedUrl)
        actions.openUrl("javascript:alert(1)") shouldBe Result.Failure(ExternalActionError.UnsupportedUrl)
    }

    @Test
    fun aFileThatIsGone_isATypedError() = runTest {
        val gone = LocalFile("/nowhere/1_a", "report.pdf", "application/pdf", sizeBytes = 5)

        actions.openFile(gone) shouldBe Result.Failure(ExternalActionError.FileGone)
        actions.shareFile(gone) shouldBe Result.Failure(ExternalActionError.FileGone)
    }

    @Test
    fun theSettingsUrl_isAUrlFoundationAccepts() {
        (NSURL.URLWithString(UIApplicationOpenSettingsURLString) != null) shouldBe true
    }

    @Test
    fun theAllowedSchemes_areUrlsFoundationAccepts() {
        listOf("https://example.com", "http://example.com", "mailto:team@example.com", "tel:+62123").forEach {
            (NSURL.URLWithString(it) != null) shouldBe true
        }
    }
}