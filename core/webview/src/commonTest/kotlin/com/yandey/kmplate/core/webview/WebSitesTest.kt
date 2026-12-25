package com.yandey.kmplate.core.webview

import com.yandey.kmplate.core.common.result.Result
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class WebSitesTest {
    private val sites = WebSites.parse("help.example.com, *.shop.test")

    @Test
    fun aBundledPage_isAloneOnItsAddress_andAnotherTextIsAnotherPage() {
        val page = bundledPage("<p>Hello</p>")

        page.sites.allows(page.url) shouldBe true
        page.sites.allows("https://help.example.com/") shouldBe false
        page shouldBe bundledPage("<p>Hello</p>")
        page shouldNotBe bundledPage("<p>Bye</p>")
    }

    @Test
    fun aPageOfAnAllowedSite_getsAnAddress() {
        listOf(
            "https://help.example.com",
            "https://help.example.com/",
            "https://HELP.example.com/faq?id=1#top",
            "https://help.example.com?next=https://evil.test/@",
            "https://nl.shop.test/a",
            "https://a.b.shop.test/a",
        ).forEach { withClue(it) { sites.address(it) shouldBe Result.Success(WebAddress(it, sites)) } }
        sites.address(" https://help.example.com/faq\n") shouldBe Result.Success(WebAddress("https://help.example.com/faq", sites))
    }

    @Test
    fun anythingElse_isRefused() {
        listOf(
            "http://help.example.com/", // readable on the way
            "https://example.com/",
            "https://evil.help.example.com/",
            "https://help.example.com.evil.test/",
            "https://evil.test/help.example.com",
            "https://evil.test/?u=https://help.example.com/",
            "https://shop.test/", // "*." is what is below it
            "https://evilshop.test/",
            "https://help.example.com@evil.test/",
            "https://help.example.com:pass@evil.test/",
            "https://help.example.com:8443/",
            "https://evil.test\\@help.example.com/",
            "https://help.example.com\\.evil.test/",
            "https://help.example.com /",
            "https://help.example.com/a b",
            "https:help.example.com",
            "https:///help.example.com",
            "https://help.example.com./",
            "https://hеlp.example.com/", // a Cyrillic "е"
            "//help.example.com",
            "file:///data/data/app/token",
            "javascript:alert(1)//https://help.example.com",
            "data:text/html,<h1>",
            "about:blank",
            "",
        ).forEach { withClue(it) { sites.address(it) shouldBe Result.Failure(WebPageError.SITE_NOT_ALLOWED) } }
    }

    @Test
    fun none_allowsNothing() {
        WebSites.parse("none").address("https://help.example.com/") shouldBe Result.Failure(WebPageError.SITE_NOT_ALLOWED)
    }

    /** Copied from a browser's address bar. */
    @Test
    fun anEntryWrittenAsTheSitesAddress_isItsHostName() {
        val copied = WebSites.parse("https://help.example.com/, HTTPS://*.Shop.test")

        copied.origins shouldBe sites.origins
        copied.address("https://help.example.com/faq") shouldBe Result.Success(WebAddress("https://help.example.com/faq", copied))
        copied.address("https://evil.test/") shouldBe Result.Failure(WebPageError.SITE_NOT_ALLOWED)
    }

    @Test
    fun anEntryThatIsNotAHostName_failsAtStartUp_andIsNamed() {
        listOf(
            "http://help.example.com",
            "https://help.example.com/faq",
            "https://help.example.com:8443",
            "https://a@help.example.com",
            "https://",
            "help.example.com/faq",
            "*",
            "*.com",
            "localhost",
            "a..b.com",
            "help.example.com,",
            "-a.com",
        ).forEach {
            withClue(it) { shouldThrow<IllegalStateException> { WebSites.parse(it) }.message shouldContain "ALLOWED_SITES" }
        }
    }

    @Test
    fun thePageItself_staysOnTheAllowedSites() {
        decide("https://help.example.com/a") shouldBe NavigationDecision.LOAD
        decide("https://evil.test/") shouldBe NavigationDecision.REFUSE
        decide("https://evil.test/", tapped = true) shouldBe NavigationDecision.OPEN_OUTSIDE
        decide("mailto:team@example.com", tapped = true) shouldBe NavigationDecision.OPEN_OUTSIDE
        decide("file:///etc/hosts") shouldBe NavigationDecision.REFUSE
    }

    @Test
    fun embeddedContent_isTheSitesChoice_butOnlyOverHttps() {
        decide("https://video.test/1", mainFrame = false) shouldBe NavigationDecision.LOAD
        decide("about:blank", mainFrame = false) shouldBe NavigationDecision.LOAD
        listOf("http://video.test/1", "file:///etc/hosts", "intent://scan", "app://open").forEach {
            withClue(it) { decide(it, mainFrame = false, tapped = true) shouldBe NavigationDecision.REFUSE }
        }
    }

    private fun decide(
        url: String,
        mainFrame: Boolean = true,
        tapped: Boolean = false,
    ) = sites.decide(url, mainFrame, tapped)
}