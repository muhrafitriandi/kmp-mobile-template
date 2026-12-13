package com.yandey.kmplate.core.network.envelope

import com.yandey.kmplate.core.common.result.DataError
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The backend's response envelope, unwrapped once in `safeApiCall`; feature code never sees it. Every field has a default, so a
 * partial or empty body still parses. If a backend has no envelope, delete this package and use `safeRawApiCall` everywhere.
 */
@Serializable
public data class BaseResponse<T>(
    @SerialName("success") val success: Boolean = false,
    @SerialName("payload") val payload: T? = null,
    @SerialName("timeStamp") val timeStamp: String? = null,
    @SerialName("correlationId") val correlationId: String? = null,
    @SerialName("token") val token: TokenResponse? = null,
    @SerialName("errors") val errors: ErrorResponse? = null,
)

@Serializable
public data class ErrorResponse(
    @SerialName("code") val code: String? = null,
    @SerialName("details") val details: List<ErrorDetailResponse> = emptyList(),
)

@Serializable
public data class ErrorDetailResponse(
    @SerialName("message") val message: String? = null,
    @SerialName("type") val type: String? = null,
)

@Serializable
public data class TokenResponse(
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
)

/** A detail names an input when its `type` is set; a blank message counts as none, so the form falls back to its own text. */
private fun ErrorDetailResponse.toFieldError(): DataError.Api.FieldError? =
    type?.takeIf { it.isNotBlank() }?.let { DataError.Api.FieldError(field = it, message = message?.takeIf(String::isNotBlank)) }