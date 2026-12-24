package com.yandey.kmplate.feature.publishers.data.remote.resource

import com.yandey.kmplate.core.testing.network.href
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Pins the URL of every resource (ADR 0016). */
class NewsInfoTest {
    @Test
    fun path_isTheOneTheApiServes() {
        href(NewsInfo()) shouldBe "v4/info/"
    }
}