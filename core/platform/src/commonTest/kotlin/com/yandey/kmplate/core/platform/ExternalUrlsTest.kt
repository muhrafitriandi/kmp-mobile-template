package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ExternalUrlsTest {
    @Test
    fun webMailAndPhoneUrlsAreAllowed_trimmed() {
        ExternalUrls.validate("https://example.com/a?b=1") shouldBe Result.Success("https://example.com/a?b=1")
        ExternalUrls.validate("  http://example.com ") shouldBe Result.Success("http://example.com")
        ExternalUrls.validate("mailto:team@example.com") shouldBe Result.Success("mailto:team@example.com")
        ExternalUrls.validate("tel:+62123") shouldBe Result.Success("tel:+62123")
        ExternalUrls.validate("HTTPS://EXAMPLE.COM") shouldBe Result.Success("HTTPS://EXAMPLE.COM")
    }

    @Test
    fun schemesThatReachIntoTheDeviceAreRefused() {
        listOf(
            "file:///data/data/app/databases/app.db",
            "intent://scan/#Intent;scheme=zxing;end",
            "javascript:alert(1)",
            "content://media/external",
            "myapp://deep/link",
        ).forEach { ExternalUrls.validate(it) shouldBe Result.Failure(ExternalActionError.UnsupportedUrl) }
    }

    @Test
    fun malformedUrlsAreRefused() {
        listOf("", "   ", "example.com", "https:", "https://", "mailto:", "https://exa mple.com", "https//example.com")
            .forEach { ExternalUrls.validate(it) shouldBe Result.Failure(ExternalActionError.UnsupportedUrl) }
    }
}