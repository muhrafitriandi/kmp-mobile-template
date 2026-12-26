package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlin.test.Test

class PlatformNetworkErrorTest {
    @Test
    fun connectionFailures_meanNoInternet() {
        listOf(UnknownHostException(), UnresolvedAddressException(), ConnectException(), NoRouteToHostException(), SocketException("Broken pipe")).forEach {
            withClue("$it") { it.platformNetworkError() shouldBe DataError.Network.NO_INTERNET }
        }
    }

    @Test
    fun socketTimeout_isATimeout() {
        SocketTimeoutException().platformNetworkError() shouldBe DataError.Network.REQUEST_TIMEOUT
    }

    @Test
    fun otherFailures_areUnknown() {
        listOf(IOException("reset"), IllegalStateException()).forEach {
            withClue("$it") { it.platformNetworkError() shouldBe DataError.Network.UNKNOWN }
        }
    }
}