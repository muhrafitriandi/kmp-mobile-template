package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException

public actual fun Exception.platformNetworkError(): DataError.Network = when (this) {
    is UnknownHostException, is UnresolvedAddressException, is ConnectException, is NoRouteToHostException -> DataError.Network.NO_INTERNET
    is SocketTimeoutException -> DataError.Network.REQUEST_TIMEOUT
    else -> DataError.Network.UNKNOWN
}