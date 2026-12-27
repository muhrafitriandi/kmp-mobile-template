package com.yandey.kmplate.feature.articles.data.remote

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.FakeFileDownloads
import com.yandey.kmplate.core.testing.network.TEST_BASE_URL
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

/** The data source on the production `HttpClient` with a MockEngine server (kmp-integration-testing, host-safe). */
class ArticleRemoteDataSourceImplTest {
    private val downloads = FakeFileDownloads()

    private fun TestScope.source(server: TestServer) = ArticleRemoteDataSourceImpl(testHttpClient(server, this), downloads)

    @Test
    fun aPage_isRequestedWithLimitAndOffset_andParsed() = runTest {
        val server = TestServer({ respondJson(PAGE) })
        val source = source(server)

        val page = source.fetchPage(offset = 40, limit = 20)

        server.requests.single().url.toString() shouldBe "${TEST_BASE_URL}v4/articles/?limit=20&offset=40"
        page.shouldBeInstanceOf<Result.Success<*>>()
        val data = (page as Result.Success).data
        data.next shouldBe "https://api.test.local/v4/articles/?limit=20&offset=60"
        data.results.single().title shouldBe "Starship"
        data.results.single().imageUrl shouldBe null
        data.results.single().publishedAt shouldBe Instant.parse("2026-12-03T10:15:00Z")
    }

    @Test
    fun aSearch_isSentWithThePage() = runTest {
        val server = TestServer({ respondJson(PAGE) })
        val source = source(server)

        source.fetchPage(offset = 0, limit = 20, search = "starship")

        server.requests.single().url.toString() shouldBe "${TEST_BASE_URL}v4/articles/?limit=20&offset=0&search=starship"
    }

    @Test
    fun aServerError_becomesANetworkError() = runTest {
        val source = source(TestServer({ respondJson("{}", HttpStatusCode.InternalServerError) }))

        source.fetchPage(0, 20) shouldBe Result.Failure(DataError.Network.SERVER_ERROR)
    }

    @Test
    fun aBodyThatIsNotThePage_becomesASerializationError() = runTest {
        val source = source(TestServer({ respondJson("<html>maintenance</html>") }))

        source.fetchPage(0, 20) shouldBe Result.Failure(DataError.Network.SERIALIZATION)
    }

    @Test
    fun aNotFound_withANonEnvelopeBody_keepsItsStatus() = runTest {
        val source = source(TestServer({ respondJson("""{"detail":"Not found."}""", HttpStatusCode.NotFound) }))

        source.fetchPage(0, 20) shouldBe Result.Failure(DataError.Network.NOT_FOUND)
    }

    @Test
    fun oneArticle_isRequestedByItsId_andParsed_andAMissingOneIsNotFound() = runTest {
        val server = TestServer({ request -> if (request.url.encodedPath.endsWith("/7/")) respondJson(ARTICLE) else respondJson("{}", HttpStatusCode.NotFound) })
        val source = source(server)

        (source.fetchArticle(7) as Result.Success).data.title shouldBe "Starship"
        source.fetchArticle(8) shouldBe Result.Failure(DataError.Network.NOT_FOUND)
        server.requests.first().url.toString() shouldBe "${TEST_BASE_URL}v4/articles/7/"
    }

    @Test
    fun anArticleWithAnUnreadableDate_stillArrives_withoutADate() = runTest {
        val body = ARTICLE.replace("2026-12-03T10:15:00Z", "soon")
        val source = source(TestServer({ respondJson(body) }))

        val article = (source.fetchArticle(7) as Result.Success).data

        article.title shouldBe "Starship"
        article.publishedAt shouldBe null
    }

    @Test
    fun aPicture_isDownloadedAsAPublicFile_underItsOwnName() = runTest {
        val url = "https://publisher.example.com/2026/starship.jpg?w=800"
        val server = TestServer({ respondJson("{}") })

        source(server).downloadPicture(url) {} shouldBe Result.Success(LocalFile("/downloads/starship.jpg", "starship.jpg", "image/jpeg", sizeBytes = 1))

        downloads.publicUrls shouldBe listOf(url)
        server.requests shouldBe emptyList() // our own server isn't asked
    }

    private companion object {
        const val ARTICLE = """{"id":7,"title":"Starship","url":"https://example.com/7","image_url":null,"news_site":"NASA",
            "summary":"Flight","published_at":"2026-12-03T10:15:00Z"}"""

        // The real API's shape, with fields the app ignores (authors, launches, …) and a null image.
        const val PAGE = """{"count":1,"next":"https://api.test.local/v4/articles/?limit=20&offset=60","previous":null,"results":[
            {"id":1,"title":"Starship","authors":[{"name":"A","socials":null}],"url":"https://example.com/1","image_url":null,
             "news_site":"NASA","summary":"Flight","published_at":"2026-12-03T10:15:00Z","updated_at":"2026-12-03T10:20:00Z",
             "featured":false,"launches":[],"events":[]}]}"""
    }
}