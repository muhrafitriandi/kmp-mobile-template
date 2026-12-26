package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException

/**
 * `java.net` failures: an unknown host, and a connection that is refused, has no route or breaks off while in use (all
 * [SocketException]s) = NO_INTERNET; socket timeout = REQUEST_TIMEOUT.
 */
@PublishedApi
internal actual fun Exception.platformNetworkError(): DataError.Network = when (this) {
    is UnknownHostException, is UnresolvedAddressException, is SocketException -> DataError.Network.NO_INTERNET
    is SocketTimeoutException -> DataError.Network.REQUEST_TIMEOUT
    else -> DataError.Network.UNKNOWN
}