package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformNetworkErrorTest {
    @Test
    fun connectionFailures_meanNoInternet() {
        listOf(UnknownHostException(), UnresolvedAddressException(), ConnectException(), NoRouteToHostException()).forEach {
            assertEquals(DataError.Network.NO_INTERNET, it.platformNetworkError(), "$it")
        }
    }

    @Test
    fun socketTimeout_isATimeout() {
        assertEquals(DataError.Network.REQUEST_TIMEOUT, SocketTimeoutException().platformNetworkError())
    }

    @Test
    fun otherFailures_areUnknown() {
        listOf(IOException("reset"), IllegalStateException()).forEach {
            assertEquals(DataError.Network.UNKNOWN, it.platformNetworkError(), "$it")
        }
    }
}