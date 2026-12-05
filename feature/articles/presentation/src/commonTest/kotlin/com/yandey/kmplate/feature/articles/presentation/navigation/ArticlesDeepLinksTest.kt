package com.yandey.kmplate.feature.articles.presentation.navigation

import com.yandey.kmplate.core.navigation.deeplink.DeepLink
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ArticlesDeepLinksTest {
    private fun parse(url: String) = articlesDeepLinks.parse(DeepLink.parse(url) ?: error("not a link: $url"))

    @Test
    fun theList_andAnArticleOnTopOfTheList() {
        parse("kmplate://articles") shouldBe listOf(ArticlesRoute.List)
        parse("kmplate://articles/") shouldBe listOf(ArticlesRoute.List)
        parse("kmplate://articles/42?utm=x") shouldBe listOf(ArticlesRoute.List, ArticlesRoute.Detail(articleId = 42))
    }

    @Test
    fun otherHosts_badIds_andExtraSegments_areNotOurs() {
        listOf(
            "kmplate://settings/1",
            "kmplate://articles/abc",
            "kmplate://articles/0",
            "kmplate://articles/-1",
            "kmplate://articles/99999999999999999999",
            "kmplate://articles/1/comments",
        ).forEach { url -> withClue(url) { parse(url) shouldBe null } }
    }
}