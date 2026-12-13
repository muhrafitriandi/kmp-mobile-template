package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSURLErrorCannotConnectToHost
import platform.Foundation.NSURLErrorCannotFindHost
import platform.Foundation.NSURLErrorDNSLookupFailed
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorNetworkConnectionLost
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLErrorTimedOut

private val noInternetCodes = setOf(
    NSURLErrorNotConnectedToInternet,
    NSURLErrorNetworkConnectionLost,
    NSURLErrorCannotFindHost,
    NSURLErrorDNSLookupFailed,
    NSURLErrorCannotConnectToHost,
)

/** Darwin wraps every failure in an `NSError`; checking only Kotlin exception types would report a lost connection as UNKNOWN. */
@PublishedApi
internal actual fun Exception.platformNetworkError(): DataError.Network {
    val nsError = (this as? DarwinHttpRequestException)?.origin
    return when {
        nsError == null || nsError.domain != NSURLErrorDomain -> DataError.Network.UNKNOWN
        nsError.code in noInternetCodes -> DataError.Network.NO_INTERNET
        nsError.code == NSURLErrorTimedOut -> DataError.Network.REQUEST_TIMEOUT
        else -> DataError.Network.UNKNOWN
    }
}