package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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

        assertEquals(Result.Success(ArticleResponse("1", "Hello")), result)
        assertEquals("${TEST_BASE_URL}articles/1", server.requests.single().url.toString())
    }

    @Test
    fun unitEndpoint_succeedsWithoutAPayload() = runTest {
        val server = TestServer({ respondJson("""{"success":true}""") })

        assertEquals(Result.Success(Unit), safeApiCall<Unit> { testHttpClient(server, this).post("comments") })
    }

    @Test
    fun successWithoutAPayload_forAnEndpointThatNeedsOne_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true}""") })

        assertEquals(Result.Failure(DataError.Network.SERIALIZATION), safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") })
    }

    @Test
    fun errorEnvelopeOn200_becomesAnApiError() = runTest {
        val server = TestServer({ respondJson("""{"success":false,"errors":{"code":"SUBSCRIPTION_REQUIRED"}}""") })

        val result = safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") }

        assertEquals(Result.Failure(DataError.Api(code = "SUBSCRIPTION_REQUIRED")), result)
    }

    @Test
    fun unsuccessfulEnvelopeWithoutErrors_getsTheFallbackCode() = runTest {
        val server = TestServer({ respondJson("""{"success":false}""") })

        assertEquals(Result.Failure(DataError.Api(code = ApiErrorCodes.UNSUCCESSFUL)), safeApiCall<Unit> { testHttpClient(server, this).get("a") })
    }

    @Test
    fun errorEnvelopeOn4xx_keepsCodeMessagesFieldAndCorrelationId() = runTest {
        val body = """
            {"success":false,"correlationId":"corr-1","errors":{"code":"VALIDATION_ERROR",
            "details":[{"message":"Too short","type":"username"},{"message":"Required","type":"password"}]}}
        """.trimIndent()
        val server = TestServer({ respondJson(body, HttpStatusCode.UnprocessableEntity) })

        val result = safeApiCall<Unit> { testHttpClient(server, this).post("login") }

        val expected = DataError.Api(code = "VALIDATION_ERROR", message = "Too short\nRequired", field = "username", correlationId = "corr-1")
        assertEquals(Result.Failure(expected), result)
    }

    @Test
    fun nonEnvelopeErrorBody_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respond("<html>Bad gateway</html>", HttpStatusCode.Forbidden) })

        assertEquals(Result.Failure(DataError.Network.FORBIDDEN), safeApiCall<Unit> { testHttpClient(server, this).post("a") })
    }

    @Test
    fun emptyErrorBody_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respondError(HttpStatusCode.NotFound) })

        assertEquals(Result.Failure(DataError.Network.NOT_FOUND), safeApiCall<Unit> { testHttpClient(server, this).get("a") })
    }

    @Test
    fun envelopeWithoutErrorsOnA4xx_fallsBackToTheStatus() = runTest {
        val server = TestServer({ respondJson("""{"success":false}""", HttpStatusCode.Conflict) })

        assertEquals(Result.Failure(DataError.Network.CONFLICT), safeApiCall<Unit> { testHttpClient(server, this).post("a") })
    }

    @Test
    fun malformedBody_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true,"payload":{"id":42""") })

        assertEquals(Result.Failure(DataError.Network.SERIALIZATION), safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") })
    }

    @Test
    fun wrongPayloadShape_isASerializationError() = runTest {
        val server = TestServer({ respondJson("""{"success":true,"payload":["not","an","object"]}""") })

        assertEquals(Result.Failure(DataError.Network.SERIALIZATION), safeApiCall<ArticleResponse> { testHttpClient(server, this).get("a") })
    }

    @Test
    fun cancellation_isRethrown_notTurnedIntoAnError() = runTest {
        val server = TestServer({ throw CancellationException("screen left") })

        assertFailsWith<CancellationException> { safeApiCall<Unit> { testHttpClient(server, this).post("a") } }
    }

    @Test
    fun unknownEngineFailure_isMappedByThePlatform() = runTest {
        val server = TestServer({ throw IllegalStateException("engine broke") })

        assertEquals(Result.Failure(DataError.Network.UNKNOWN), safeApiCall<Unit> { testHttpClient(server, this).post("a") })
    }

    @Test
    fun rawCall_returnsTheBodyWithoutAnEnvelope() = runTest {
        val server = TestServer({ respondJson("""{"id":"1","title":"Raw"}""") })

        assertEquals(Result.Success(ArticleResponse("1", "Raw")), safeRawApiCall<ArticleResponse> { testHttpClient(server, this).get("a") })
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
            429 to DataError.Network.TOO_MANY_REQUESTS,
            500 to DataError.Network.SERVER_ERROR,
            502 to DataError.Network.SERVER_ERROR,
            503 to DataError.Network.SERVICE_UNAVAILABLE,
            599 to DataError.Network.SERVER_ERROR,
            302 to DataError.Network.UNKNOWN,
            418 to DataError.Network.UNKNOWN,
            600 to DataError.Network.UNKNOWN,
        )

        expected.forEach { (status, error) -> assertEquals(error, status.toNetworkError(), "status=$status") }
    }
}