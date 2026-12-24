package com.yandey.kmplate.core.network.envelope

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.safeApiCall
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ErrorDisplayResponseTest {
    private fun actionOf(action: String?, target: String? = null) =
        ErrorDisplayResponse(title = "Paused", primary = ErrorButtonResponse(action = action, target = target)).toNotice()?.primary?.action

    @Test
    fun theDisplayBlock_reachesTheCaller_throughTheErrorEnvelope() = runTest {
        val body = """
            {"success":false,"errors":{"code":"PAUSED","display":{"title":"Paused","description":"Back at 9.","imageUrl":"https://cdn.example.com/p.png",
            "primary":{"label":"Try again","action":"retry"},"secondary":{"label":"Status","action":"open_url","target":"https://status.example.com"},"new":1}}}
        """.trimIndent()
        val server = TestServer({ respondJson(body, HttpStatusCode.ServiceUnavailable) })

        val notice = ErrorNotice(
            title = "Paused",
            description = "Back at 9.",
            imageUrl = "https://cdn.example.com/p.png",
            primary = ErrorNotice.Button("Try again", ErrorNotice.Action.Retry),
            secondary = ErrorNotice.Button("Status", ErrorNotice.Action.OpenUrl("https://status.example.com")),
        )
        safeApiCall<Unit> { testHttpClient(server, this).post("a") } shouldBe Result.Failure(DataError.Api(code = "PAUSED", notice = notice))
    }

    @Test
    fun anUnknownAction_orOneWithoutItsTarget_onlyCloses() {
        listOf(actionOf("run_script", "x"), actionOf(null), actionOf("open_url"), actionOf("deep_link", " "), actionOf("dismiss")).forEach {
            it shouldBe ErrorNotice.Action.Dismiss
        }
        actionOf("deep_link", "kmplate://articles/7") shouldBe ErrorNotice.Action.OpenLink("kmplate://articles/7")
    }

    @Test
    fun aBlockWithNothingToRead_isNoNotice() {
        listOf(ErrorDisplayResponse(), ErrorDisplayResponse(title = " ", primary = ErrorButtonResponse("OK"))).forEach { it.toNotice() shouldBe null }
    }

    @Test
    fun aPictureThatIsNotHttps_isLeftOut() {
        listOf("http://cdn.example.com/p.png", "file:///data/p.png", "").forEach { url ->
            withClue(url) { ErrorDisplayResponse(title = "Paused", imageUrl = url).toNotice()?.imageUrl shouldBe null }
        }
    }
}