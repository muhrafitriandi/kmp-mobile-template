package com.yandey.kmplate.core.network.envelope

import com.yandey.kmplate.core.common.result.DataError
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The backend's response envelope, unwrapped once in `safeApiCall`; feature code never sees it. Every field has a default, so a
 * partial or empty body still parses. If a backend has no envelope, delete this package and use `safeRawApiCall` everywhere.
 *
 * @property success Whether the call succeeded. False with no [errors] still counts as a failure.
 * @property payload The data, when [success] is true.
 * @property timeStamp When the server answered, as the server formats it.
 * @property correlationId The server's id for this call, for support; copied into DataError.Api.
 * @property token New tokens, when the call issued any.
 * @property errors What went wrong, when [success] is false.
 */
@Serializable
data class BaseResponse<T>(
    @SerialName("success") val success: Boolean = false,
    @SerialName("payload") val payload: T? = null,
    @SerialName("timeStamp") val timeStamp: String? = null,
    @SerialName("correlationId") val correlationId: String? = null,
    @SerialName("token") val token: TokenResponse? = null,
    @SerialName("errors") val errors: ErrorResponse? = null,
)

/**
 * The envelope's error block.
 *
 * @property code The backend's error code.
 * @property details One entry per problem; an entry with a [ErrorDetailResponse.type] names an input field.
 * @property display What to show the user, when the backend decides it (kmp-network, "Envelope").
 */
@Serializable
data class ErrorResponse(
    @SerialName("code") val code: String? = null,
    @SerialName("details") val details: List<ErrorDetailResponse> = emptyList(),
    @SerialName("display") val display: ErrorDisplayResponse? = null,
)

/**
 * One problem in an error response.
 *
 * @property message Text the user can read, or null.
 * @property type The input field it belongs to, or null for a general problem.
 */
@Serializable
data class ErrorDetailResponse(
    @SerialName("message") val message: String? = null,
    @SerialName("type") val type: String? = null,
)

/**
 * Tokens the server issued with a response.
 *
 * @property accessToken The access token.
 * @property accessTokenExp When the access token expires, as the server sends it.
 * @property refreshToken The refresh token.
 * @property refreshTokenExp When the refresh token expires, as the server sends it.
 */
@Serializable
data class TokenResponse(
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("accessTokenExp") val accessTokenExp: Long? = null,
    @SerialName("refreshToken") val refreshToken: String? = null,
    @SerialName("refreshTokenExp") val refreshTokenExp: Long? = null,
)

private const val DETAIL_SEPARATOR = "\n"

@PublishedApi
internal fun BaseResponse<*>.toApiError(fallbackCode: String): DataError.Api = DataError.Api(
    code = errors?.code ?: fallbackCode,
    message = errors?.details?.mapNotNull { it.message?.takeIf(String::isNotBlank) }?.joinToString(DETAIL_SEPARATOR)?.ifEmpty { null },
    fieldErrors = errors?.details.orEmpty().mapNotNull { it.toFieldError() },
    correlationId = correlationId,
    notice = errors?.display?.toNotice(),
)

/** A detail names an input when its `type` is set; a blank message counts as none, so the form falls back to its own text. */
private fun ErrorDetailResponse.toFieldError(): DataError.Api.FieldError? =
    type?.takeIf { it.isNotBlank() }?.let { DataError.Api.FieldError(field = it, message = message?.takeIf(String::isNotBlank)) }