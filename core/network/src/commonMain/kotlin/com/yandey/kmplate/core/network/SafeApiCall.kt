package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.network.envelope.BaseResponse
import com.yandey.kmplate.core.network.envelope.toApiError
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlin.reflect.typeOf

/** Envelope endpoints: returns the unwrapped payload, or the envelope's error as [DataError.Api] (kmp-network skill, "safeApiCall" section). */
suspend inline fun <reified T> safeApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> =
    safeRawApiCall<BaseResponse<T>> { request() }.flatMap { envelope ->
        val payload = envelope.payload ?: (Unit as? T)
        val succeeded = envelope.success && envelope.errors == null
        when {
            succeeded && payload != null -> Result.Success(payload)

            // The backend said "success" but sent no payload for an endpoint that needs one.
            succeeded -> Result.Failure(unreadableResponse(typeOf<T>(), cause = null))

            else -> Result.Failure(envelope.toApiError(fallbackCode = ApiErrorCodes.UNSUCCESSFUL))
        }
    }

/** Endpoints without the envelope (third-party APIs, or a backend without one). */
suspend inline fun <reified T> safeRawApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> = remoteCall { request().body<T>() }

/** The error boundary: every failure of [block] becomes a [DataError], by design. */
@Suppress("TooGenericExceptionCaught", "SwallowedException")
@PublishedApi
internal suspend inline fun <reified T> remoteCall(crossinline block: suspend () -> T): Result<T, DataError.Remote> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: ResponseException) {
    // 3xx/4xx/5xx, because expectSuccess = true. A readable error envelope wins over the bare status.
    Result.Failure(e.response.envelopeErrorOrNull() ?: e.response.status.value.toNetworkError())
} catch (e: HttpRequestTimeoutException) {
    Result.Failure(DataError.Network.REQUEST_TIMEOUT)
} catch (e: ContentConvertException) {
    // Ktor wraps JSON failures (JsonConvertException), so SerializationException alone misses them.
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: SerializationException) {
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: NoTransformationFoundException) {
    // Not JSON at all, such as a proxy's HTML page with a 200.
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: Exception) {
    Result.Failure(e.reportedNetworkError())
}

/**
 * The error envelope of a failed response, or null when the body isn't one (proxy HTML, empty body). Never for a 426: an
 * envelope is the server's final answer, and a write that was refused for the app's version has to wait for the update.
 */
@Suppress("TooGenericExceptionCaught", "SwallowedException") // any parse failure means "not an envelope"
@PublishedApi
internal suspend fun HttpResponse.envelopeErrorOrNull(): DataError.Api? = try {
    body<BaseResponse<JsonElement>>().takeIf { it.errors != null && status != HttpStatusCode.UpgradeRequired }
        ?.toApiError(fallbackCode = ApiErrorCodes.HTTP_PREFIX + status.value)?.copy(needsLogin = status == HttpStatusCode.Unauthorized)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/** The [DataError.Network] for this HTTP status code; an unlisted status maps to UNKNOWN. */
@Suppress("CyclomaticComplexMethod") // one branch per documented status
@PublishedApi
internal fun Int.toNetworkError(): DataError.Network = when (this) {
    HttpStatus.BAD_REQUEST -> DataError.Network.BAD_REQUEST
    HttpStatus.UNAUTHORIZED -> DataError.Network.UNAUTHORIZED
    HttpStatus.FORBIDDEN -> DataError.Network.FORBIDDEN
    HttpStatus.NOT_FOUND -> DataError.Network.NOT_FOUND
    HttpStatus.REQUEST_TIMEOUT -> DataError.Network.REQUEST_TIMEOUT
    HttpStatus.CONFLICT -> DataError.Network.CONFLICT
    HttpStatus.PAYLOAD_TOO_LARGE -> DataError.Network.PAYLOAD_TOO_LARGE
    HttpStatus.UPDATE_REQUIRED -> DataError.Network.UPDATE_REQUIRED
    HttpStatus.TOO_MANY_REQUESTS -> DataError.Network.TOO_MANY_REQUESTS
    HttpStatus.SERVICE_UNAVAILABLE -> DataError.Network.SERVICE_UNAVAILABLE
    in HttpStatus.SERVER_ERRORS -> DataError.Network.SERVER_ERROR
    else -> DataError.Network.UNKNOWN
}

/** Connectivity and timeout failures differ per engine: `java.net` on Android, `NSURLErrorDomain` on iOS. */
@PublishedApi
internal expect fun Exception.platformNetworkError(): DataError.Network

/** Codes this client invents when the backend gave none. */
@PublishedApi
internal object ApiErrorCodes {
    /** A 2xx response whose envelope says `success: false` and carries no error code. */
    const val UNSUCCESSFUL: String = "UNSUCCESSFUL"

    /** Prefix for an error response with no code of its own: `HTTP_` + the status, e.g. `HTTP_500`. */
    const val HTTP_PREFIX: String = "HTTP_"
}

internal object HttpStatus {
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val REQUEST_TIMEOUT = 408
    const val CONFLICT = 409
    const val PAYLOAD_TOO_LARGE = 413
    const val UPDATE_REQUIRED = 426
    const val TOO_MANY_REQUESTS = 429
    const val SERVICE_UNAVAILABLE = 503
    val SERVER_ERRORS = 500..599
}