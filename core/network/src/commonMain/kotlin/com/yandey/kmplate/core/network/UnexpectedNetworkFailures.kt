package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import kotlinx.io.IOException
import kotlinx.serialization.serializerOrNull
import kotlin.reflect.KType

/** Reports that a response for [type] can't be read, and gives the error for it. A null [cause] means it had no payload. */
@PublishedApi
internal fun unreadableResponse(type: KType, cause: Exception?): DataError.Network {
    val reason = if (cause == null) NO_PAYLOAD else cause::class.simpleName.orEmpty()
    UnexpectedFailures.report(UnreadableResponseException(type.serialName(), reason))
    return DataError.Network.SERIALIZATION
}

/** The error for any other failure of a call. A broken connection is expected; what isn't I/O at all is a bug, and is reported. */
@PublishedApi
internal fun Exception.reportedNetworkError(): DataError.Network = platformNetworkError().also {
    if (it == DataError.Network.UNKNOWN && this !is IOException) UnexpectedFailures.report(this)
}

/** `com.app.BaseResponse<com.app.ArticleResponse>`. Serial names, because R8 renames classes and leaves these alone. */
private fun KType.serialName(): String {
    val name = serializerOrNull(this)?.descriptor?.serialName ?: UNKNOWN_TYPE
    val arguments = arguments.mapNotNull { it.type?.serialName() }
    return if (arguments.isEmpty()) name else arguments.joinToString(prefix = "$name<", postfix = ">")
}

private const val NO_PAYLOAD = "no payload"
private const val UNKNOWN_TYPE = "an unknown type"