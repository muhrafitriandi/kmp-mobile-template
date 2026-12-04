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
├── connectivity/               ConnectivityObserver, ConnectivityStatus (+ actuals)
└── di/CoreNetworkModule.kt     (Phase 5)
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
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        socketTimeoutMillis = SOCKET_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }
    install(HttpRequestRetry) {
        // Retry only "system failures" (5xx, timeouts, I/O) and only idempotent requests. Never 4xx, never POST/PATCH.
        retryIf(maxRetries = MAX_RETRIES) { request, response -> request.method in IDEMPOTENT && response.status.value >= 500 }
        retryOnExceptionIf(maxRetries = MAX_RETRIES) { request, cause -> request.method in IDEMPOTENT && cause !is CancellationException }
        exponentialDelay(maxDelayMs = MAX_RETRY_DELAY_MS)
    }
    install(Auth) {
        bearer {
            loadTokens { tokens.current() }
            refreshTokens { tokens.refresh() }        // single-flight refresh lives in TokenProvider
        }
    }
    install(CommonHeaders) { providers = headerProviders }
    install(Logging) {
        this.logger = logger.asKtorLogger()
        level = config.logLevel                       // dev: BODY, qa: HEADERS, prod: NONE (kmp-build-logic §Environments)
        sanitizeHeader { it == HttpHeaders.Authorization || it == HttpHeaderNames.CLIENT_ID }
    }
    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }
}

internal val NetworkJson = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

private val IDEMPOTENT = setOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Put, HttpMethod.Delete, HttpMethod.Options)
private const val CONNECT_TIMEOUT_MS = 15_000L
private const val SOCKET_TIMEOUT_MS = 30_000L
private const val REQUEST_TIMEOUT_MS = 30_000L
private const val MAX_RETRIES = 2
private const val MAX_RETRY_DELAY_MS = 5_000L
```

- **The engine is the only platform part:** `createPlatformEngine(config)` (OkHttp on Android, Darwin on iOS), bound in Phase 5 wiring. Tests pass `MockEngine`; give it the test dispatcher (`MockEngineConfig.dispatcher`) so retry back-off runs in virtual time.
- `TokenProvider { suspend fun current(): BearerTokens?; suspend fun refresh(): BearerTokens? }` lives in `core:network`. Its implementation (tokens in `SecureStore`, single-flight refresh against the backend) belongs to whoever owns authentication, because `core:network` may only depend on `core:common`.
- `NetworkConfig` is built from BuildKonfig **once, in the Koin provider function**. Nothing else reads BuildKonfig.
- No client-side circuit breaker, and no "is connected?" check before a request. Let the request fail and map the exception. Both were tried in the reference Android project and caused more harm than good (see the research doc).

### More than one backend host

One client per host. The default client is unqualified. Another host gets its own `@Named` client built by the same factory with a different `baseUrl`:

```kotlin
@Single @Named("auth")
fun authHttpClient(engine: HttpClientEngine, config: NetworkConfig, /* … */) =
    createHttpClient(engine, config.copy(baseUrl = config.authBaseUrl), /* … */)
```

The remote data source that needs it asks for `@Named("auth") HttpClient`. Never build absolute URLs by string concatenation in a data source.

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

internal fun BaseResponse<*>.toApiError(fallbackCode: String): DataError.Api = DataError.Api(
    code = errors?.code ?: fallbackCode,
    message = errors?.details?.mapNotNull { it.message }?.joinToString("\n")?.ifBlank { null },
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
            else -> Result.Failure(envelope.toApiError(fallbackCode = "UNSUCCESSFUL"))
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
    body<BaseResponse<JsonElement>>().takeIf { it.errors != null }?.toApiError(fallbackCode = "HTTP_${status.value}")
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null                                             // not an envelope (proxy HTML, empty body): fall back to the status code
}

fun Int.toNetworkError(): DataError.Network = when (this) {
    400 -> DataError.Network.BAD_REQUEST
    401 -> DataError.Network.UNAUTHORIZED
    403 -> DataError.Network.FORBIDDEN
    404 -> DataError.Network.NOT_FOUND
    408 -> DataError.Network.REQUEST_TIMEOUT
    409 -> DataError.Network.CONFLICT
    413 -> DataError.Network.PAYLOAD_TOO_LARGE
    429 -> DataError.Network.TOO_MANY_REQUESTS
    503 -> DataError.Network.SERVICE_UNAVAILABLE
    in 500..599 -> DataError.Network.SERVER_ERROR
    else -> DataError.Network.UNKNOWN
}

expect fun Exception.platformNetworkError(): DataError.Network
```

Usage, inside a data source implementation:

```kotlin
override suspend fun fetchPage(page: Int): Result<ArticlePageResponse, DataError.Remote> =
    safeApiCall { client.get(ArticlesEndpoints.ARTICLES) { parameter(ArticlesEndpoints.Query.PAGE, page) } }
```

### Platform actuals

On Android (OkHttp engine), connectivity failures are `java.net` exceptions. On iOS (Darwin engine) they are `DarwinHttpRequestException` wrapping an `NSError`. If iOS only checked `UnresolvedAddressException`, a lost connection would show up as "unknown" instead of "no internet".

```kotlin
// androidMain
actual fun Exception.platformNetworkError(): DataError.Network = when (this) {
    is UnknownHostException, is UnresolvedAddressException, is ConnectException -> DataError.Network.NO_INTERNET
    is SocketTimeoutException -> DataError.Network.REQUEST_TIMEOUT
    else -> DataError.Network.UNKNOWN
}

// iosMain
actual fun Exception.platformNetworkError(): DataError.Network {
    val nsError = (this as? DarwinHttpRequestException)?.origin ?: return DataError.Network.UNKNOWN
    if (nsError.domain != NSURLErrorDomain) return DataError.Network.UNKNOWN
    return when (nsError.code) {
        NSURLErrorNotConnectedToInternet, NSURLErrorNetworkConnectionLost, NSURLErrorCannotFindHost,
        NSURLErrorDNSLookupFailed, NSURLErrorCannotConnectToHost -> DataError.Network.NO_INTERNET
        NSURLErrorTimedOut -> DataError.Network.REQUEST_TIMEOUT
        else -> DataError.Network.UNKNOWN
    }
}
```

`UNKNOWN` failures and every `DataError.Api` are logged through Kermit with the `correlationId` (`core:observability`), never with `printStackTrace()`.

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

Built-in providers (plain `@Single` classes, or `binds = [HeaderProvider::class]` on the two provider functions that need a config value; see `kmp-di-koin` §When `binds` is needed) in `core:network`, collected by the `List<HeaderProvider>` parameter of the `httpClient` provider, see `kmp-di-koin`):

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

Some backends return a fresh `token` inside any envelope (sliding sessions). When yours does, a second client plugin reads it in `onResponse` and stores it through `TokenProvider` → `SecureStore` (never DataStore):

```kotlin
val EnvelopeTokenCapture = createClientPlugin("EnvelopeTokenCapture", ::EnvelopeTokenCaptureConfig) {
    val tokens = pluginConfig.tokens
    onResponse { response ->
        val token = try {
            response.body<BaseResponse<JsonElement>>().token
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null                                    // not an envelope: nothing to capture
        } ?: return@onResponse
        tokens.save(token)
    }
}
```

**Recipe, not built:** it depends on the backend. Phase 4 confirmed that a failed response body can be read again (`envelopeErrorOrNull` does it after `ResponseException`), so the data source still sees the body after this plugin. Delete the recipe if the backend doesn't rotate tokens this way.

---

## Endpoints

Paths and query parameter names are `internal` constants **per feature**, in the feature's data module. There is no global routes object that every feature depends on.

```kotlin
// feature/articles/data/.../remote/ArticlesEndpoints.kt
internal object ArticlesEndpoints {
    const val ARTICLES = "articles"
    const val COMMENTS = "comments"
    fun article(id: String) = "articles/$id"

    object Query {
        const val PAGE = "page"
        const val LIMIT = "limit"
    }
}
```

Paths are relative (no leading `/`), so `defaultRequest`'s base URL applies.

---

## Connectivity

```kotlin
enum class ConnectivityStatus { AVAILABLE, UNAVAILABLE, UNKNOWN }

interface ConnectivityObserver {
    val status: StateFlow<ConnectivityStatus>   // starts at UNKNOWN; UNKNOWN means "assume online"
}
```

- Android implementation (`androidMain`): `ConnectivityManager.registerDefaultNetworkCallback`, `AVAILABLE` only with `NET_CAPABILITY_VALIDATED`. iOS implementation (`iosMain`): `nw_path_monitor` on a background dispatch queue. Each is a separate class behind the common interface, not `expect`/`actual`. Both run in `callbackFlow`, `.conflate()` (a status: only the latest matters), and become a `StateFlow` with `stateIn(appScope, SharingStarted.Eagerly, UNKNOWN)`. One `@Single` per app.
- **Use it for UI and scheduling only:** an offline banner, or triggering a refresh when the status goes back to `AVAILABLE`.
- **Never gate a request on it.** The status lags behind reality, and "connected" doesn't mean the API is reachable (captive portals, VPNs). The request itself is the only reliable check, and `safeApiCall` reports `NO_INTERNET` correctly.
- ViewModels reach it through a use case (`ObserveConnectivityUseCase` in the shared domain), never directly.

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
- [ ] A `MockEngine` test covers success, an error envelope, and a non-envelope error body (`kmp-integration-testing`).
