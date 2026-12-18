package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import platform.Foundation.NSURL
import platform.UIKit.UIApplicationOpenSettingsURLString
import kotlin.test.Test

/**
 * The iOS contract parts a test host can check: no UIApplication runs in a simulator test, so nothing is opened or
 * presented; the URL checks happen before UIKit is touched.
 */
class ExternalActionsSimulatorTest {
    private val actions = ExternalActionsImpl()

    @Test
    fun anUnsupportedUrl_isRefusedBeforeUIKit() {
        actions.openUrl("file:///private/var/mobile/secret") shouldBe Result.Failure(ExternalActionError.UnsupportedUrl)
        actions.openUrl("javascript:alert(1)") shouldBe Result.Failure(ExternalActionError.UnsupportedUrl)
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