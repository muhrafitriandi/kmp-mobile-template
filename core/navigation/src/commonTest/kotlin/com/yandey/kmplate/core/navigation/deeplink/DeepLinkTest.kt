package com.yandey.kmplate.core.navigation.deeplink

import com.yandey.kmplate.core.navigation.NavRoute
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class DeepLinkTest {
    private data class Route(val id: String) : NavRoute

    private val start = Route("start")
    private val itemParser = DeepLinkParser { link -> if (link.host == "items") link.path.map(::Route) else null }

    @Test
    fun parse_splitsSchemeHostPathAndQuery_caseInsensitiveSchemeAndHost() {
        DeepLink.parse("KMPlate://Articles/42/comments?sort=new&page=2#top") shouldBe
            DeepLink(scheme = "kmplate", host = "articles", path = listOf("42", "comments"), query = mapOf("sort" to "new", "page" to "2"))
    }

    @Test
    fun parse_decodesPercentEscapes_includingMultiByteUtf8_andDropsEmptySegments() {
        val link = DeepLink.parse("app://search//caf%C3%A9%20%F0%9F%9A%80/?q=a%26b&flag")
        link?.path shouldBe listOf("café 🚀")
        link?.query shouldBe mapOf("q" to "a&b", "flag" to "")
    }

    @Test
    fun parse_keepsABrokenEscape_asText() {
        DeepLink.parse("app://x/100%/%zz")?.path shouldBe listOf("100%", "%zz")
    }

    @Test
    fun parse_rejectsWhatIsNotALink() {
        listOf("", "articles/1", "://articles", "1app://x", "app:/x", "app://").forEach { url ->
            withClue(url) { DeepLink.parse(url) shouldBe null }
        }
    }

    @Test
    fun resolve_usesTheFirstParserThatOwnsTheLink() {
        resolveDeepLink("app://items/a/b", listOf(DeepLinkParser { null }, itemParser), start) shouldBe listOf(Route("a"), Route("b"))
    }

    @Test
    fun resolve_fallsBackToTheStartRoute_forUnknownOrMalformedLinks_orAnEmptyAnswer() {
        listOf("app://unknown/1", "not a link", "app://items").forEach { url ->
            withClue(url) { resolveDeepLink(url, listOf(itemParser), start) shouldBe listOf(start) }
        }
    }
}