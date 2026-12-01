package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSCocoaErrorDomain
import platform.Foundation.NSError
import platform.Foundation.NSURLErrorBadServerResponse
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorNetworkConnectionLost
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLErrorTimedOut
import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformNetworkErrorTest {
    private fun darwinError(domain: String?, code: Long) = DarwinHttpRequestException(NSError.errorWithDomain(domain, code, null))

    @Test
    fun connectionFailures_meanNoInternet() {
        listOf(NSURLErrorNotConnectedToInternet, NSURLErrorNetworkConnectionLost).forEach {
            assertEquals(DataError.Network.NO_INTERNET, darwinError(NSURLErrorDomain, it).platformNetworkError(), "code=$it")
        }
    }

    @Test
    fun timeout_isATimeout() {
        assertEquals(DataError.Network.REQUEST_TIMEOUT, darwinError(NSURLErrorDomain, NSURLErrorTimedOut).platformNetworkError())
    }

    @Test
    fun otherCodesDomainsAndExceptions_areUnknown() {
        assertEquals(DataError.Network.UNKNOWN, darwinError(NSURLErrorDomain, NSURLErrorBadServerResponse).platformNetworkError())
        assertEquals(DataError.Network.UNKNOWN, darwinError(NSCocoaErrorDomain, NSURLErrorTimedOut).platformNetworkError())
        assertEquals(DataError.Network.UNKNOWN, IllegalStateException().platformNetworkError())
    }
}