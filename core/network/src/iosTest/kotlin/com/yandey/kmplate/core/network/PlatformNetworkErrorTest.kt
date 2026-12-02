package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSCocoaErrorDomain
import platform.Foundation.NSError
import platform.Foundation.NSURLErrorBadServerResponse
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorNetworkConnectionLost
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLErrorTimedOut
import kotlin.test.Test

class PlatformNetworkErrorTest {
    private fun darwinError(domain: String?, code: Long) = DarwinHttpRequestException(NSError.errorWithDomain(domain, code, null))

    @Test
    fun connectionFailures_meanNoInternet() {
        listOf(NSURLErrorNotConnectedToInternet, NSURLErrorNetworkConnectionLost).forEach {
            withClue("code=$it") { darwinError(NSURLErrorDomain, it).platformNetworkError() shouldBe DataError.Network.NO_INTERNET }
        }
    }

    @Test
    fun timeout_isATimeout() {
        darwinError(NSURLErrorDomain, NSURLErrorTimedOut).platformNetworkError() shouldBe DataError.Network.REQUEST_TIMEOUT
    }

    @Test
    fun otherCodesDomainsAndExceptions_areUnknown() {
        darwinError(NSURLErrorDomain, NSURLErrorBadServerResponse).platformNetworkError() shouldBe DataError.Network.UNKNOWN
        darwinError(NSCocoaErrorDomain, NSURLErrorTimedOut).platformNetworkError() shouldBe DataError.Network.UNKNOWN
        IllegalStateException().platformNetworkError() shouldBe DataError.Network.UNKNOWN
    }
}