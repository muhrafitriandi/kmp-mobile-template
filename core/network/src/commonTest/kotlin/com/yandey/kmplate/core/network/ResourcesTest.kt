package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import io.kotest.matchers.shouldBe
import io.ktor.client.plugins.resources.get
import io.ktor.resources.Resource
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test

/** `createHttpClient` builds URLs from resources under the environment's base URL (ADR 0016). */
class ResourcesTest {
    @Serializable
    @Resource("v1/items/")
    private class Items(
        val page: Int? = null,
        val query: String? = null,
    ) {
        @Serializable
        @Resource("{id}")
        class ById(
            val parent: Items = Items(),
            val id: Long,
        )
    }

    private val ok = TestServer({ respondJson("{}") })

    @Test
    fun aResource_resolvesUnderTheBaseUrl_keepingItsBasePath() = runTest {
        testHttpClient(ok, this, baseUrl = "https://api.test.local/api/").get(Items(page = 2))

        ok.requests.single().url.toString() shouldBe "https://api.test.local/api/v1/items/?page=2"
    }

    @Test
    fun nullQueryParameters_areLeftOut_andValuesAreEncoded() = runTest {
        testHttpClient(ok, this).get(Items(query = "a b&c"))

        ok.requests.single().url.toString() shouldBe "https://api.test.local/v1/items/?query=a+b%26c"
    }

    @Test
    fun aNestedResource_appendsItsPathParameter() = runTest {
        testHttpClient(ok, this).get(Items.ById(id = 42))

        ok.requests.single().url.toString() shouldBe "https://api.test.local/v1/items/42"
    }
}