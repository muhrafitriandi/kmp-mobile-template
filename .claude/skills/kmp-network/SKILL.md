---
name: kmp-network
description: |
  The core:network module of this Kotlin Multiplatform (Android + iOS) template - the shared Ktor HttpClient factory (engines, timeouts, expectSuccess, retry rules, logging per environment with header sanitizing, bearer Auth), the backend response envelope BaseResponse<T> and its single unwrapping point, safeApiCall / safeRawApiCall with Android and iOS actuals, the CommonHeaders client plugin fed by HeaderProvider multibindings (language, device info, client id, request id), envelope token rotation, per-feature endpoint constants, multiple base URLs, ConnectivityObserver, and optional certificate pinning. Use this skill whenever creating or changing the HttpClient, a request header, an API response model, the envelope, safeApiCall, a remote data source's HTTP call, timeouts or retries, logging of HTTP traffic, connectivity status, a second backend host, or SSL pinning. Trigger on phrases like "HttpClient", "Ktor client", "BaseResponse", "response envelope", "payload", "error envelope", "safeApiCall", "header", "Accept-Language", "device info header", "request id", "correlation id", "timeout", "retry", "HttpRequestRetry", "logging interceptor", "base URL", "endpoint", "ApiRoutes", "connectivity", "offline banner", "certificate pinning", or "SSL pinning".
---

# KMP Network (`core:network`)

Owns **how the app talks HTTP**. Related skills:
- `kmp-error-handling`: `Result`, `DataError` (incl. `DataError.Remote` / `DataError.Api`)
- `kmp-data-layer`: remote data sources call the helpers defined here
- `kmp-build-logic` §Environments: where base URLs, log levels and pins come from
- `kmp-mobile-app-template` §Approved stack: Ktor and its plugins

All of it is `commonMain` except the engine, the platform exception mapping, device/locale info, connectivity and pinning, each a few lines in `androidMain`/`iosMain`. Decisions: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

---

## Module contents

```text
core/network/src/commonMain/kotlin/com/yandey/kmplate/core/network/
├── HttpClientFactory.kt        createHttpClient(...)
├── NetworkConfig.kt            data class + fromBuildKonfig() (the only BuildKonfig reader): baseUrl, clientId, logLevel, certificatePins
├── envelope/BaseResponse.kt    BaseResponse<T>, ErrorResponse, ErrorDetailResponse, TokenResponse
├── TokenProvider.kt            interface for the Auth plugin (implemented by whoever owns authentication)
├── SafeApiCall.kt              safeApiCall, safeRawApiCall, Int.toNetworkError(), expect platformNetworkError
├── engine/PlatformEngine.kt    expect createPlatformEngine(config): OkHttp / Darwin, pinning when certificatePins is set
├── header/HeaderProvider.kt    fun interface HeaderProvider, CommonHeaders plugin, HttpHeaderNames
├── header/HeaderProviders.kt   built-in providers, DeviceInfo, expect currentLanguageTag() / currentDeviceInfo()
├── connectivity/               ConnectivityObserver, ConnectivityStatus
└── di/CoreNetworkModule.kt     NetworkConfig, engine, the two config-based header providers, HttpClient

core/network/src/{androidMain,iosMain}/kotlin/com/yandey/kmplate/core/network/
├── PlatformNetworkError.*.kt   actual platformNetworkError()
├── engine/PlatformEngine.*.kt  OkHttp / Darwin (+ pinning)
├── header/PlatformInfo.*.kt    actual currentLanguageTag() / currentDeviceInfo()
├── connectivity/ConnectivityObserverImpl.kt   one class per platform
└── di/PlatformNetworkBindings.*.kt            deviceInfo(): app version from the package manager / Info.plist
```

---

## HttpClient factory

```kotlin
fun createHttpClient(
    engine: HttpClientEngine,
    config: NetworkConfig,
    headerProviders: List<HeaderProvider>,
    tokens: TokenProvider,
    logger: Logger,                                   // Kermit
): HttpClient = HttpClient(engine) {
    expectSuccess = true                              // non-2xx throws ResponseException → safeApiCall maps it
    followRedirects = false                           // a redirect from our API is a bug; surface it

    install(ContentNegotiation) { json(NetworkJson) }
    install(HttpTimeout) {
        connectTimeoutMillis = HttpClientDefaults.CONNECT_TIMEOUT_MS
        socketTimeoutMillis = HttpClientDefaults.SOCKET_TIMEOUT_MS
        requestTimeoutMillis = HttpClientDefaults.REQUEST_TIMEOUT_MS
    }
    install(HttpRequestRetry) {
        // Only system failures (5xx, I/O), only idempotent methods: never 4xx, never POST/PATCH.
        retryIf(maxRetries = HttpClientDefaults.MAX_RETRIES) { request, response ->
            request.method in HttpClientDefaults.IDEMPOTENT_METHODS && response.status.value >= HttpClientDefaults.FIRST_SERVER_ERROR
        }
        retryOnExceptionIf(maxRetries = HttpClientDefaults.MAX_RETRIES) { request, cause ->
            request.method in HttpClientDefaults.IDEMPOTENT_METHODS && cause !is CancellationException
        }
        exponentialDelay(maxDelayMs = HttpClientDefaults.MAX_RETRY_DELAY_MS)
    }
    install(Auth) {
        bearer {
            loadTokens { tokens.current() }
            refreshTokens { tokens.refresh() }        // single-flight refresh lives in TokenProvider
        }
    }
    install(CommonHeaders) { providers = headerProviders }
    install(Logging) {
        val networkLogger = logger.withTag(HttpClientDefaults.LOG_TAG)
        this.logger = object : KtorLogger {           // import io.ktor.client.plugins.logging.Logger as KtorLogger
            override fun log(message: String) = networkLogger.d { message }
        }
        level = config.logLevel                       // dev: BODY, qa: HEADERS, prod: NONE (kmp-build-logic §Environments)
        sanitizeHeader { it == HttpHeaders.Authorization || it == HttpHeaderNames.CLIENT_ID }
    }
    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }
}

/** Lenient on purpose: new or missing backend fields must not break older app versions. */
internal val NetworkJson = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

internal object HttpClientDefaults {
    const val LOG_TAG = "Network"
    const val CONNECT_TIMEOUT_MS = 15_000L
    const val SOCKET_TIMEOUT_MS = 30_000L
    const val REQUEST_TIMEOUT_MS = 30_000L
    const val MAX_RETRIES = 2
    const val MAX_RETRY_DELAY_MS = 5_000L
    const val FIRST_SERVER_ERROR = 500
    val IDEMPOTENT_METHODS = setOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Put, HttpMethod.Delete, HttpMethod.Options)
}
```

Wiring (live code):

```kotlin
// commonMain — di/CoreNetworkModule.kt
@Module
@ComponentScan("com.yandey.kmplate.core.network")
@Configuration
class CoreNetworkModule {
    @Single fun networkConfig(): NetworkConfig = NetworkConfig.fromBuildKonfig()      // the only BuildKonfig reader
    @Single fun httpClientEngine(config: NetworkConfig): HttpClientEngine = createPlatformEngine(config)

    @Single(binds = [HeaderProvider::class])
    fun clientIdHeaderProvider(config: NetworkConfig): ClientIdHeaderProvider = ClientIdHeaderProvider(config.clientId)

    @Single(binds = [HeaderProvider::class])
    fun deviceInfoHeaderProvider(deviceInfo: DeviceInfo): DeviceInfoHeaderProvider = DeviceInfoHeaderProvider(deviceInfo)

    @Single
    fun httpClient(engine: HttpClientEngine, config: NetworkConfig, headerProviders: List<HeaderProvider>, tokens: TokenProvider, logger: Logger): HttpClient =
        createHttpClient(engine, config, headerProviders, tokens, logger)
}

// NetworkConfig.kt: baseUrl (absolute, ends with "/"), clientId, logLevel, certificatePins (default empty)
internal fun NetworkConfig.Companion.fromBuildKonfig(): NetworkConfig = NetworkConfig(
    baseUrl = BuildKonfig.BASE_URL,                         // <ENV>_CORE_NETWORK_BASE_URL_STRING
    clientId = BuildKonfig.CLIENT_ID,                       // <ENV>_CORE_NETWORK_CLIENT_ID_STRING
    logLevel = parseLogLevel(BuildKonfig.HTTP_LOG_LEVEL),   // <ENV>_CORE_NETWORK_HTTP_LOG_LEVEL_STRING; unknown value fails fast
)
```

- **The engine is the only platform part:** `createPlatformEngine(config)` (OkHttp on Android, Darwin on iOS), bound by `httpClientEngine` above.
- Tests build the production client with `testHttpClient(server, scope)` on a `TestServer` (`core:testing`): a `MockEngine` on the test scheduler, so retry back-off runs in virtual time (`kmp-integration-testing` §Remote data source + TestServer).
- `TokenProvider { suspend fun current(): BearerTokens?; suspend fun refresh(): BearerTokens? }` lives in `core:network`. Its implementation (tokens in `SecureStore`, single-flight refresh against the backend) belongs to whoever owns authentication, because `core:network` may only depend on `core:common`. Until then `:composeApp` binds `SignedOutTokenProvider` (no `Authorization` header); an auth feature replaces it.
- `NetworkConfig` is built from BuildKonfig **once, in the Koin provider function**. Nothing else reads BuildKonfig. A new env key also needs a value per environment in `env.properties` and a GitHub Variable or Secret for CI.
- No client-side circuit breaker, and no "is connected?" check before a request. Let the request fail and map the exception. Both were tried in the reference Android project and caused more harm than good ([research](../../../docs/research/advanced-multi-modular-architecture.md), [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md)).

### More than one backend host

One client per host. The default client is unqualified. Another host gets its own `@Named` client built by the same factory with a different `baseUrl` (illustrative, not in the template):

```kotlin
// 1. NetworkConfig gets `val authBaseUrl: String`, read in fromBuildKonfig() from <ENV>_CORE_NETWORK_AUTH_BASE_URL_STRING
// 2. KoinQualifiers (core:common) gets `const val AUTH_HTTP_CLIENT = "auth_http_client"`
@Single
@Named(KoinQualifiers.AUTH_HTTP_CLIENT)
fun authHttpClient(engine: HttpClientEngine, config: NetworkConfig, headerProviders: List<HeaderProvider>, tokens: TokenProvider, logger: Logger): HttpClient =
    createHttpClient(engine, config.copy(baseUrl = config.authBaseUrl), headerProviders, tokens, logger)
```

The remote data source that needs it asks for `@Named(KoinQualifiers.AUTH_HTTP_CLIENT) client: HttpClient`. Qualifiers are constants, never literals (`kmp-di-koin`). Pinning applies to the base URL host only, so a pinned second host needs its own engine. Never build absolute URLs by string concatenation in a data source.

---

## Envelope: `BaseResponse<T>`

The backend wraps every response in one JSON shape. It is modeled once, in `core:network`, and **unwrapped once**, in `safeApiCall`. Feature code never sees the envelope.

```json
{ "success": true, "payload": { … }, "timeStamp": "…", "correlationId": "…",
  "token": { "accessToken": "…", "accessTokenExp": 0, "refreshToken": "…", "refreshTokenExp": 0 },
  "errors": { "code": "VALIDATION_ERROR", "details": [ { "message": "…", "type": "username" } ] } }
```

```kotlin
@Serializable
data class BaseResponse<T>(
    @SerialName("success") val success: Boolean = false,
    @SerialName("payload") val payload: T? = null,
    @SerialName("timeStamp") val timeStamp: String? = null,
    @SerialName("correlationId") val correlationId: String? = null,
    @SerialName("token") val token: TokenResponse? = null,
    @SerialName("errors") val errors: ErrorResponse? = null,
)

@Serializable
data class ErrorResponse(
    @SerialName("code") val code: String? = null,
    @SerialName("details") val details: List<ErrorDetailResponse> = emptyList(),
)

@Serializable
data class ErrorDetailResponse(
    @SerialName("message") val message: String? = null,
    @SerialName("type") val type: String? = null,
)

@Serializable
data class TokenResponse(
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("accessTokenExp") val accessTokenExp: Long? = null,
    @SerialName("refreshToken") val refreshToken: String? = null,
    @SerialName("refreshTokenExp") val refreshTokenExp: Long? = null,
)

private const val DETAIL_SEPARATOR = "\n"

@PublishedApi   // called from the inline safeApiCall
internal fun BaseResponse<*>.toApiError(fallbackCode: String): DataError.Api = DataError.Api(
    code = errors?.code ?: fallbackCode,
    message = errors?.details?.mapNotNull { it.message }?.joinToString(DETAIL_SEPARATOR)?.ifBlank { null },
    field = errors?.details?.firstNotNullOfOrNull { it.type },
    correlationId = correlationId,
)
```

- Every envelope field has a default, so a partial or empty body still parses.
- Success means `success == true && errors == null`. A `payload` of `null` is valid only for `Unit` endpoints.
- If a project's backend has **no** envelope, delete `envelope/` and use `safeRawApiCall` everywhere. That is the only place to change.

---

## safeApiCall

Remote data source **implementations** call it (`kmp-data-layer`). It turns every outcome of an HTTP call into `Result<T, DataError.Remote>`:

```kotlin
// envelope endpoints: returns the unwrapped payload
suspend inline fun <reified T> safeApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> =
    safeRawApiCall<BaseResponse<T>> { request() }.flatMap { envelope ->
        val payload = envelope.payload ?: (Unit as? T)
        when {
            envelope.success && envelope.errors == null && payload != null -> Result.Success(payload)
            envelope.success && envelope.errors == null -> Result.Failure(DataError.Network.SERIALIZATION)
            else -> Result.Failure(envelope.toApiError(fallbackCode = ApiErrorCodes.UNSUCCESSFUL))
        }
    }

// endpoints without the envelope (third-party APIs, or a backend without one)
suspend inline fun <reified T> safeRawApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> =
    try {
        Result.Success(request().body<T>())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ResponseException) {               // 3xx/4xx/5xx because expectSuccess = true
        Result.Failure(e.response.envelopeErrorOrNull() ?: e.response.status.value.toNetworkError())
    } catch (e: HttpRequestTimeoutException) {
        Result.Failure(DataError.Network.REQUEST_TIMEOUT)
    } catch (e: ContentConvertException) {           // Ktor wraps JSON failures (JsonConvertException)
        Result.Failure(DataError.Network.SERIALIZATION)
    } catch (e: SerializationException) {
        Result.Failure(DataError.Network.SERIALIZATION)
    } catch (e: Exception) {
        Result.Failure(e.platformNetworkError())     // expect/actual below
    }

suspend fun HttpResponse.envelopeErrorOrNull(): DataError.Api? = try {
    body<BaseResponse<JsonElement>>().takeIf { it.errors != null }?.toApiError(fallbackCode = ApiErrorCodes.HTTP_PREFIX + status.value)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null                                             // not an envelope (proxy HTML, empty body): fall back to the status code
}

fun Int.toNetworkError(): DataError.Network = when (this) {
    HttpStatus.BAD_REQUEST -> DataError.Network.BAD_REQUEST
    HttpStatus.UNAUTHORIZED -> DataError.Network.UNAUTHORIZED
    HttpStatus.FORBIDDEN -> DataError.Network.FORBIDDEN
    HttpStatus.NOT_FOUND -> DataError.Network.NOT_FOUND
    HttpStatus.REQUEST_TIMEOUT -> DataError.Network.REQUEST_TIMEOUT
    HttpStatus.CONFLICT -> DataError.Network.CONFLICT
    HttpStatus.PAYLOAD_TOO_LARGE -> DataError.Network.PAYLOAD_TOO_LARGE
    HttpStatus.TOO_MANY_REQUESTS -> DataError.Network.TOO_MANY_REQUESTS
    HttpStatus.SERVICE_UNAVAILABLE -> DataError.Network.SERVICE_UNAVAILABLE
    in HttpStatus.SERVER_ERRORS -> DataError.Network.SERVER_ERROR
    else -> DataError.Network.UNKNOWN
}

expect fun Exception.platformNetworkError(): DataError.Network

/** Codes this client invents when the backend gave none. */
object ApiErrorCodes {
    const val UNSUCCESSFUL = "UNSUCCESSFUL"
    const val HTTP_PREFIX = "HTTP_"
}

internal object HttpStatus {
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val REQUEST_TIMEOUT = 408
    const val CONFLICT = 409
    const val PAYLOAD_TOO_LARGE = 413
    const val TOO_MANY_REQUESTS = 429
    const val SERVICE_UNAVAILABLE = 503
    val SERVER_ERRORS = 500..599
}
```

Usage, inside a data source implementation:

```kotlin
// No envelope: feature/articles/data/.../remote/ArticleRemoteDataSourceImpl.kt (live code)
override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
    client.get(ArticlesEndpoints.ARTICLES) {
        parameter(ArticlesEndpoints.Query.LIMIT, limit)
        parameter(ArticlesEndpoints.Query.OFFSET, offset)
    }
}

// Envelope endpoint without a payload (illustrative): EmptyResult<DataError.Remote>
override suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote> =
    safeApiCall<Unit> { client.post(CommentsEndpoints.COMMENTS) { setBody(request) } }
```

### Platform actuals

On Android (OkHttp engine), connectivity failures are `java.net` exceptions. On iOS (Darwin engine) they are `DarwinHttpRequestException` wrapping an `NSError`. If iOS only checked `UnresolvedAddressException`, a lost connection would show up as "unknown" instead of "no internet".

```kotlin
// androidMain (live code)
actual fun Exception.platformNetworkError(): DataError.Network = when (this) {
    is UnknownHostException, is UnresolvedAddressException, is ConnectException, is NoRouteToHostException -> DataError.Network.NO_INTERNET
    is SocketTimeoutException -> DataError.Network.REQUEST_TIMEOUT
    else -> DataError.Network.UNKNOWN
}

// iosMain (live code)
private val noInternetCodes = setOf(
    NSURLErrorNotConnectedToInternet, NSURLErrorNetworkConnectionLost, NSURLErrorCannotFindHost,
    NSURLErrorDNSLookupFailed, NSURLErrorCannotConnectToHost,
)

actual fun Exception.platformNetworkError(): DataError.Network {
    val nsError = (this as? DarwinHttpRequestException)?.origin
    return when {
        nsError == null || nsError.domain != NSURLErrorDomain -> DataError.Network.UNKNOWN
        nsError.code in noInternetCodes -> DataError.Network.NO_INTERNET
        nsError.code == NSURLErrorTimedOut -> DataError.Network.REQUEST_TIMEOUT
        else -> DataError.Network.UNKNOWN
    }
}
```

Both actuals have host / simulator tests (`PlatformNetworkErrorTest` in `androidHostTest` and `iosTest`).

**Not built yet:** logging of `UNKNOWN` failures and `DataError.Api` errors. When a project adds it, log through Kermit (`core:observability`) with the `correlationId`, never with `printStackTrace()`, and never log tokens or request bodies outside the `Logging` plugin's level.

---

## Headers

Every request carries the same set of app headers. They come from `HeaderProvider`s, which a small client plugin applies. Each provider owns one header, so adding a header means adding one class, and the plugin never changes.

```kotlin
fun interface HeaderProvider {
    /** Returns the header to add, or null to skip it for this request. Called per request. */
    suspend fun provide(): Pair<String, String>?
}

class CommonHeadersConfig { var providers: List<HeaderProvider> = emptyList() }

val CommonHeaders = createClientPlugin("CommonHeaders", ::CommonHeadersConfig) {
    val providers = pluginConfig.providers
    onRequest { request, _ ->
        providers.forEach { provider ->
            val (name, value) = provider.provide() ?: return@forEach
            if (value.isNotBlank() && !request.headers.contains(name)) request.headers.append(name, value)
        }
    }
}
```

Built-in providers live in `core:network` (`header/HeaderProviders.kt`). `AcceptLanguageHeaderProvider` and `RequestIdHeaderProvider` are plain `@Single` classes. `ClientIdHeaderProvider` and `DeviceInfoHeaderProvider` need a value, so they are `@Single(binds = [HeaderProvider::class])` functions in `CoreNetworkModule` (`kmp-di-koin` §When `binds` is needed); `DeviceInfo` itself comes from `deviceInfo()` in `di/PlatformNetworkBindings.{android,ios}.kt`. The `httpClient` provider collects them all through its `List<HeaderProvider>` parameter.

| Provider | Header | Value |
| --- | --- | --- |
| `AcceptLanguageHeaderProvider` | `Accept-Language` | current platform language tag, read **per request** (`expect fun currentLanguageTag()`) |
| `ClientIdHeaderProvider` | `X-Client-Id` | `NetworkConfig.clientId` (per environment) |
| `RequestIdHeaderProvider` | `X-Request-Id` | `Uuid.random()` per request, also logged, to match client and server logs |
| `DeviceInfoHeaderProvider` | `X-Device-Info` | JSON of `DeviceInfo(platform, osVersion, model, appVersion)`, computed once. `DeviceInfo` is a platform binding: the app version comes from the package manager (Android) or `CFBundleShortVersionString` (iOS), never from config |

- **`Authorization` is never a header provider.** The `Auth` plugin owns it, including refresh.
- A header the backend requires on every call is a provider. A header for one endpoint is set in that data source's request builder.
- Header names live in `HttpHeaderNames` (custom) or Ktor's `HttpHeaders` (standard). No string literals at call sites.
- Sensitive headers are listed in the `Logging` plugin's `sanitizeHeader`. Add new secret headers there in the same change.

### Token rotation through the envelope (optional)

Some backends return a fresh `token` inside any envelope (sliding sessions). When yours does, a second client plugin reads it in `onResponse` and hands it to the auth owner, which writes it to `SecureStore` (never DataStore). `TokenProvider` has no write method, so the plugin takes a callback:

```kotlin
class EnvelopeTokenCaptureConfig {
    /** Set by the auth owner when the client is built: saves the new tokens in SecureStore. */
    var onToken: suspend (TokenResponse) -> Unit = {}
}

val EnvelopeTokenCapture = createClientPlugin("EnvelopeTokenCapture", ::EnvelopeTokenCaptureConfig) {
    val onToken = pluginConfig.onToken
    onResponse { response ->
        val token = try {
            response.body<BaseResponse<JsonElement>>().token
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null                                    // not an envelope: nothing to capture
        } ?: return@onResponse
        onToken(token)
    }
}
```

**Recipe, not built:** it depends on the backend. Install it in `createHttpClient` (with `onToken` passed in) only when the backend rotates tokens this way. A response body can be read more than once (`envelopeErrorOrNull` reads it again after `ResponseException`, covered by `SafeApiCallTest`), so the data source still gets the body after this plugin. Add a `TestServer` test that the token is captured and the payload still arrives.

---

## Endpoints

Paths and query parameter names are `internal` constants **per feature**, in the feature's data module. There is no global routes object that every feature depends on.

```kotlin
// feature/articles/data/.../remote/ArticlesEndpoints.kt (live code)
internal object ArticlesEndpoints {
    const val ARTICLES = "v4/articles/"

    object Query {
        const val LIMIT = "limit"
        const val OFFSET = "offset"
    }
}

// A path with a parameter is a function in the same object (illustrative)
internal object CommentsEndpoints {
    const val COMMENTS = "comments"
    fun articleComments(articleId: Long) = "articles/$articleId/comments"
}
```

Paths are relative (no leading `/`) and `NetworkConfig.baseUrl` is absolute and ends with `/`, so `defaultRequest`'s base URL applies. A path parameter is a function in the endpoints object; a query parameter goes through `parameter(Query.X, value)`, never string concatenation.

---

## Connectivity

```kotlin
enum class ConnectivityStatus { AVAILABLE, UNAVAILABLE, UNKNOWN }

interface ConnectivityObserver {
    val status: StateFlow<ConnectivityStatus>   // starts at UNKNOWN; UNKNOWN means "assume online"
}
```

- Android implementation (`androidMain`): `ConnectivityManager.registerDefaultNetworkCallback`, `AVAILABLE` only with `NET_CAPABILITY_INTERNET` **and** `NET_CAPABILITY_VALIDATED`, `UNAVAILABLE` on `onLost` / `onUnavailable`. iOS implementation (`iosMain`): `nw_path_monitor` on a background dispatch queue, `AVAILABLE` when the path is `satisfied`. Each is a separate `ConnectivityObserverImpl` class behind the common interface, not `expect`/`actual`. Both run in `callbackFlow`, `.conflate()` (a status: only the latest matters) and `.distinctUntilChanged()`, and become a `StateFlow` with `stateIn(@Named(KoinQualifiers.APP_SCOPE) appScope, SharingStarted.Eagerly, UNKNOWN)`. One `@Single` per app.
- **Use it for UI and scheduling only:** an offline banner, or triggering a refresh when the status goes back to `AVAILABLE`.
- **Never gate a request on it.** The status lags behind reality, and "connected" doesn't mean the API is reachable (captive portals, VPNs). The request itself is the only reliable check, and `safeApiCall` reports `NO_INTERNET` correctly.
- ViewModels reach it through a use case, never directly: presentation may not depend on `core:network`. Nothing uses it yet; the first feature that needs it adds an `ObserveConnectivityUseCase` in a shared `domain:<name>` module, with the `ConnectivityObserver` adapter in a shared `data:<name>` module (`kmp-module-structure`).

---

## Certificate pinning (optional, per app)

Off by default. Turn it on when the app's threat model asks for it, and only for hosts you control.

- Pins are SHA-256 SPKI hashes in `NetworkConfig.certificatePins` (empty by default). To enable: add `<ENV>_CORE_NETWORK_CERT_PINS_STRING` (comma-separated) to env.properties / CI env vars and map it in `fromBuildKonfig()`. Always ship **at least two pins** (current + backup key), or a certificate rotation bricks every installed app.
- `createPlatformEngine` applies them for the base URL host only. Android: in the OkHttp engine config, `config { certificatePinner(CertificatePinner.Builder().add(host, *pins).build()) }`.
- iOS: in the Darwin engine config, `handleChallenge(io.ktor.client.engine.darwin.certificates.CertificatePinner.Builder().add(host, *pins).build())`.
- An empty pin list means "no pinning" (e.g. a local dev backend), never "trust everything".
- **Never** install a trust-all `TrustManager`, a hostname verifier that returns `true`, or an iOS challenge handler that accepts any certificate, not even in debug. Use a real certificate for the dev backend, or Android's `network_security_config` debug overrides for a local CA.

---

## Checklist: a new endpoint

- [ ] Request body `<Action>Request` and response `<Name>Response` (+ nested `<Name>Dto`) are `internal @Serializable` with `@SerialName` everywhere (`kmp-data-layer`).
- [ ] The path is a constant in `<Feature>Endpoints`.
- [ ] The remote data source impl calls `safeApiCall` (envelope) or `safeRawApiCall` (no envelope) and returns `Result<…, DataError.Remote>`.
- [ ] Non-idempotent calls (POST/PATCH) are not retried. If the backend supports an idempotency key, send it as a header from the request builder.
- [ ] Known backend error codes the feature reacts to are mapped in the repository (`kmp-error-handling` §Feature errors).
- [ ] A `TestServer` + `testHttpClient` test covers success, an error envelope (or the API's own error body), and a non-JSON error body, like `ArticleRemoteDataSourceImplTest` (`kmp-integration-testing`).
- [ ] A new header, base URL or env key: a `HeaderProvider`, a `NetworkConfig` field read in `fromBuildKonfig()`, a value per environment in `env.properties` and a GitHub Variable or Secret for CI; secret headers added to `sanitizeHeader`.
