package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test

private typealias Answer = MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

/** What a call reports to the crash reporter (ADR 0029), next to the error it returns. */
class UnexpectedNetworkFailuresTest {
    @Serializable
    @SerialName("Account")
    private data class AccountResponse(val email: String)

    @Test
    fun aResponseTheAppCannotRead_isReportedOnce_withItsType_andWithoutItsContent() = runTest {
        val wrongShape: Answer = { respondJson("""{"success":true,"payload":{"email":["ana@example.com"]}}""") }
        val noPayload: Answer = { respondJson("""{"success":true}""") }
        val html: Answer = { respond("<p>ana@example.com</p>", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString())) }

        listOf(wrongShape, noPayload, html).forEach { answer ->
            val reported = unexpectedFailuresDuring { post<List<AccountResponse>>(answer) shouldBe Result.Failure(DataError.Network.SERIALIZATION) }

            val failure = reported.single()
            (failure is UnreadableResponseException) shouldBe true
            withClue(failure.message) { ("<Account>" in failure.message.orEmpty()) shouldBe true }
            failure.stackTraceToString() shouldNotContain "ana@example.com"
        }
    }

    @Test
    fun anExceptionThatIsNotIo_isReportedAsItIs() = runTest {
        val bug = IllegalStateException("engine broke")

        val reported = unexpectedFailuresDuring { post<Unit> { throw bug } shouldBe Result.Failure(DataError.Network.UNKNOWN) }

        reported.map { it.message } shouldBe listOf(bug.message)
    }

    @Test
    fun expectedFailures_areNotReported() = runTest {
        val answers = mapOf<String, Answer>(
            "404" to { respondError(HttpStatusCode.NotFound) },
            "500 with an HTML page" to { respond("<html>", HttpStatusCode.InternalServerError) },
            "the backend's error" to { respondJson("""{"success":false,"errors":{"code":"TAKEN"}}""") },
            "a lost connection" to { throw IOException("connection reset") },
        )

        answers.forEach { (name, answer) -> withClue(name) { unexpectedFailuresDuring { post<Unit>(answer) }.shouldBeEmpty() } }
    }

    private suspend inline fun <reified T> TestScope.post(noinline answer: Answer): Result<T, DataError.Remote> =
        safeApiCall<T> { testHttpClient(TestServer(answer), this).post("account") }
}