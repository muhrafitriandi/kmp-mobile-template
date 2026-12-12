package com.yandey.kmplate.feature.articles.data.remote.resource

import com.yandey.kmplate.core.testing.network.href
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Pins the URLs the app sent before the move to resources (ADR 0016): trailing slash and query order included. */
class ArticlesTest {
    @Test
    fun aPage_keepsThePathTheTrailingSlashAndTheQueryOrder() {
        href(Articles(limit = 20, offset = 0)) shouldBe "v4/articles/?limit=20&offset=0"
    }

    @Test
    fun withoutParameters_onlyThePathIsLeft() {
        href(Articles()) shouldBe "v4/articles/"
    }
}