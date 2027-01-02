package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.TEST_BASE_URL
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.respondJson
import com.yandey.kmplate.core.testing.network.testHttpClient
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test

class SafeApiCallTest {
    @Serializable
    private data class ArticleResponse(
        val id: String,
        val title: String,
    )

    @Test
    fun success_unwrapsThePayload() = runTest {
        val server = TestServer({ respondJson("""{"success":true,"payload":{"id":"1","title":"Hello"},"unknownField":1}""") })

        val result = safeApiCall<ArticleResponse> { testHttpClient(server, this).get("articles/1") }

        result shouldBe Result.Success(ArticleResponse("1", "Hello"))
        server.requests.single().url.toString() shouldBe "${TEST_BASE_URL}articles/1"
    }

    @Test
    fun unitEndpoint_succeedsWithoutAPayload() = runTest {
        val server = TestServer({ respondJson("""{"success":true}""") })

        safeApiCall<Unit> { testHttpClient(server, this).post("comments") } shouldBe Result.Success(Unit)
    }

    @Test
    fun successWithoutAPayload_forAnEndpointThatNeedsOne_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true}""") })

        safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") } shouldBe Result.Failure(DataError.Network.SERIALIZATION)
    }

    @Test
    fun errorEnvelopeOn200_becomesAnApiError() = runTest {
        val server = TestServer({ respondJson("""{"success":false,"errors":{"code":"SUBSCRIPTION_REQUIRED"}}""") })

        val result = safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") }

        result shouldBe Result.Failure(DataError.Api(code = "SUBSCRIPTION_REQUIRED"))
    }

    @Test
    fun unsuccessfulEnvelopeWithoutErrors_getsTheFallbackCode() = runTest {
        val server = TestServer({ respondJson("""{"success":false}""") })

        safeApiCall<Unit> { testHttpClient(server, this).get("a") } shouldBe Result.Failure(DataError.Api(code = ApiErrorCodes.UNSUCCESSFUL))
    }

    @Test
    fun errorEnvelopeOn4xx_keepsCodeMessagesEveryFieldErrorAndCorrelationId() = runTest {
        val body = """
            {"success":false,"correlationId":"corr-1","errors":{"code":"VALIDATION_ERROR",
            "details":[{"message":"Too short","type":"username"},{"message":"Required","type":"password"}]}}
        """.trimIndent()
        val server = TestServer({ respondJson(body, HttpStatusCode.UnprocessableEntity) })

        val result = safeApiCall<Unit> { testHttpClient(server, this).post("login") }

        val expected = DataError.Api(
            code = "VALIDATION_ERROR",
            message = "Too short\nRequired",
            fieldErrors = listOf(DataError.Api.FieldError("username", "Too short"), DataError.Api.FieldError("password", "Required")),
            correlationId = "corr-1",
        )
        result shouldBe Result.Failure(expected)
    }

    @Test
    fun detailsWithoutAType_areNoFieldError_andBlankMessagesAreDropped() = runTest {
        val body = """
            {"success":false,"errors":{"code":"VALIDATION_ERROR","details":[
            {"message":"Try again later"},{"message":"Bad","type":" "},{"message":"  ","type":"email"},{"type":"username","extra":1}]}}
        """.trimIndent()
        val server = TestServer({ respondJson(body, HttpStatusCode.BadRequest) })

        val result = safeApiCall<Unit> { testHttpClient(server, this).post("profile") }

        val expected = DataError.Api(
            code = "VALIDATION_ERROR",
            message = "Try again later\nBad",
            fieldErrors = listOf(DataError.Api.FieldError("email"), DataError.Api.FieldError("username")),
        )
        result shouldBe Result.Failure(expected)
    }

    @Test
    fun nonEnvelopeErrorBody_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respond("<html>Bad gateway</html>", HttpStatusCode.Forbidden) })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") } shouldBe Result.Failure(DataError.Network.FORBIDDEN)
    }

    @Test
    fun emptyErrorBody_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.NotFound) })

        safeApiCall<Unit> { testHttpClient(server, this).get("a") } shouldBe Result.Failure(DataError.Network.NOT_FOUND)
    }

    @Test
    fun envelopeWithoutErrorsOnA4xx_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respondJson("""{"success":false}""", HttpStatusCode.Conflict) })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") } shouldBe Result.Failure(DataError.Network.CONFLICT)
    }

    @Test
    fun aVersionThatIsTooOld_isNoFinalRefusal_evenWithAnEnvelope() = runTest {
        val server = TestServer({ respondJson("""{"success":false,"errors":{"code":"OLD_APP","message":"Update"}}""", HttpStatusCode.UpgradeRequired) })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") } shouldBe Result.Failure(DataError.Network.UPDATE_REQUIRED)
    }

    @Test
    fun a401WithAnEnvelope_keepsItsCodeForTheLoginForm_andIsNoFinalRefusal() = runTest {
        val server = TestServer({ respondJson("""{"success":false,"errors":{"code":"WRONG_PASSWORD"}}""", HttpStatusCode.Unauthorized) })

        safeApiCall<Unit> { testHttpClient(server, this).post("login") } shouldBe Result.Failure(DataError.Api(code = "WRONG_PASSWORD", needsLogin = true))
    }

    @Test
    fun malformedBody_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true,"payload":{"id":42""") })

        safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") } shouldBe Result.Failure(DataError.Network.SERIALIZATION)
    }

    @Test
    fun wrongPayloadShape_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true,"payload":["not","an","object"]}""") })

        safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") } shouldBe Result.Failure(DataError.Network.SERIALIZATION)
    }

    @Test
    fun cancellation_isRethrown_notTurnedIntoAnError() = runTest {
        val server = TestServer({ throw CancellationException("screen left") })

        shouldThrow<CancellationException> { safeApiCall<Unit> { testHttpClient(server, this).post("a") } }
    }

    @Test
    fun unknownEngineFailure_isMappedByThePlatform() = runTest {
        val server = TestServer({ throw IllegalStateException("engine broke") })

        safeApiCall<Unit> { testHttpClient(server, this).post("a") } shouldBe Result.Failure(DataError.Network.UNKNOWN)
    }

    @Test
    fun rawCall_returnsTheBodyWithoutAnEnvelope() = runTest {
        val server = TestServer({ respondJson("""{"id":"1","title":"Raw"}""") })

        safeRawApiCall<ArticleResponse> { testHttpClient(server, this).get("a") } shouldBe Result.Success(ArticleResponse("1", "Raw"))
    }

    @Test
    fun statusCodes_mapToNetworkErrors() {
        val expected = mapOf(
            400 to DataError.Network.BAD_REQUEST,
            401 to DataError.Network.UNAUTHORIZED,
            403 to DataError.Network.FORBIDDEN,
            404 to DataError.Network.NOT_FOUND,
            408 to DataError.Network.REQUEST_TIMEOUT,
            409 to DataError.Network.CONFLICT,
            413 to DataError.Network.PAYLOAD_TOO_LARGE,
            426 to DataError.Network.UPDATE_REQUIRED,
            429 to DataError.Network.TOO_MANY_REQUESTS,
            500 to DataError.Network.SERVER_ERROR,
            502 to DataError.Network.SERVER_ERROR,
            503 to DataError.Network.SERVICE_UNAVAILABLE,
            599 to DataError.Network.SERVER_ERROR,
            302 to DataError.Network.UNKNOWN,
            418 to DataError.Network.UNKNOWN,
            600 to DataError.Network.UNKNOWN,
        )

        expected.forEach { (status, error) -> withClue("status=$status") { status.toNetworkError() shouldBe error } }
    }
}