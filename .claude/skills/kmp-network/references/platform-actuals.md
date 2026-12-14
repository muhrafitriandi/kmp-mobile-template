# Platform actuals of platformNetworkError

Detail for **kmp-network** [Platform actuals](../SKILL.md#platform-actuals). The rule stays in `SKILL.md`; this file holds the live Android and iOS code.

**[KMP]** On Android (OkHttp engine), connectivity failures are `java.net` exceptions. On iOS (Darwin engine) they are `DarwinHttpRequestException` wrapping an `NSError`. If iOS only checked `UnresolvedAddressException`, a lost connection would show up as "unknown" instead of "no internet".

```kotlin
// core/network — androidMain, PlatformNetworkError.android.kt (live code)
internal actual fun Exception.platformNetworkError(): DataError.Network = when (this) {
    is UnknownHostException, is UnresolvedAddressException, is ConnectException, is NoRouteToHostException -> DataError.Network.NO_INTERNET
    is SocketTimeoutException -> DataError.Network.REQUEST_TIMEOUT
    else -> DataError.Network.UNKNOWN
}

// core/network — iosMain, PlatformNetworkError.ios.kt (live code)
private val noInternetCodes = setOf(
    NSURLErrorNotConnectedToInternet,
    NSURLErrorNetworkConnectionLost,
    NSURLErrorCannotFindHost,
    NSURLErrorDNSLookupFailed,
    NSURLErrorCannotConnectToHost,
)

/** Darwin wraps every failure in an `NSError`; checking only Kotlin exception types would report a lost connection as UNKNOWN. */
internal actual fun Exception.platformNetworkError(): DataError.Network {
    val nsError = (this as? DarwinHttpRequestException)?.origin
    return when {
        nsError == null || nsError.domain != NSURLErrorDomain -> DataError.Network.UNKNOWN
        nsError.code in noInternetCodes -> DataError.Network.NO_INTERNET
        nsError.code == NSURLErrorTimedOut -> DataError.Network.REQUEST_TIMEOUT
        else -> DataError.Network.UNKNOWN
    }
}
```

- **[Project]** Both actuals have host / simulator tests (`PlatformNetworkErrorTest` in `androidHostTest` and `iosTest`).
- **[Project] Not built yet:** logging of `UNKNOWN` failures and `DataError.Api` errors. When a project adds it, log through Kermit (`core:observability`) with the `correlationId`, never with `printStackTrace()`, and never log tokens or request bodies outside the `Logging` plugin's level.
