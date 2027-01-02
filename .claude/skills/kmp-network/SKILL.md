---
name: kmp-network
description: |
  The core:network module of this KMP (Android + iOS) project - the shared Ktor HttpClient factory (engines, timeouts, retries, logging with header sanitizing, bearer auth through TokenProvider), NetworkConfig from the app's environment, the BaseResponse<T> envelope and its single unwrapping point, safeApiCall / safeRawApiCall with Android and iOS actuals, HeaderProvider multibindings, Ktor Resources, multiple base URLs, ConnectivityObserver, and optional certificate pinning. Use it when changing the HttpClient, a request header, the envelope, safeApiCall, a remote call, timeouts or retries, HTTP logging, connectivity, a second backend host, or SSL pinning. Not for repository or DTO design (kmp-data-layer). Trigger on "HttpClient", "Ktor client", "Retrofit", "OkHttp interceptor", "BaseResponse", "response envelope", "safeApiCall", "header", "Accept-Language", "timeout", "retry", "logging interceptor", "base URL", "endpoint", "@Resource", "connectivity", "offline banner", "certificate pinning", or "SSL pinning".
---

# KMP Network (`core:network`)

`core:network` owns **how the app talks HTTP**, on Android and iOS. All of it is `commonMain` except the engine, the platform exception mapping, device/locale info, connectivity and pinning, each a few lines in `androidMain` / `iosMain`. `core:network` may depend only on `core:common`. Decisions: [ADR 0004](../../../docs/adr/0004-network-config-and-storage-patterns.md).

> For `Result`, `DataError` (incl. `DataError.Remote` / `DataError.Api`) and feature errors, see **kmp-error-handling**; for remote data sources, DTOs and repositories that call the helpers defined here, **kmp-data-layer**; for where base URLs, log levels and pins come from, **kmp-build-logic** [Environments](../kmp-build-logic/SKILL.md#environments-dev--qa--prod); for bindings and qualifiers, **kmp-di-koin**; for `TestServer` / `testHttpClient`, **kmp-integration-testing**; for where a shared connectivity use case lives, **kmp-module-structure**; for Ktor and its plugins, **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Ktor]** | General Ktor client / HTTP practice: true in any codebase |
| **[Kotlin]** | General Kotlin practice (inline functions, cancellation) |
| **[KMP]** | What changes because the code must run on Android (OkHttp) **and** iOS (Darwin) |
| **[Project]** | A mandatory rule of this project, often enforced by the build (`SafeApiCallTest`, `HttpClientFactoryTest`, `HeaderProvidersTest`, `PlatformNetworkErrorTest`, `checkModuleDependencies`, `parseLogLevel` failing fast, Detekt), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks code in `core:network`, which every project keeps. **Abridged** blocks drop KDoc or lines marked `// …`. In code, `<base package>` stands for your project's root package.
- **`articles`** examples (`Articles`, `ArticleRemoteDataSourceImpl`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy.
- Every other name (`Comments`, `CreateCommentRequest`, `AuthHttpClient`, `authBaseUrl`, `EnvelopeTokenCapture`) is **illustrative**.

Versions in use when this skill was last checked: Ktor 3.6.2, Kermit 2.2.0, kotlinx-serialization 1.13.0. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact | Added by |
| --- | --- | --- |
| `HttpClient`, `ContentNegotiation`, `Auth`, `Logging`, `HttpRequestRetry`, `HttpTimeout` | bundle `ktor-common` (`ktor-client-core`, `-content-negotiation`, `-auth`, `-logging`, `ktor-serialization-kotlinx-json`), `commonMain` | `api` of `core:network` |
| OkHttp / Darwin engine | `ktor-client-okhttp` (`androidMain`), `ktor-client-darwin` (`iosMain`) | `core:network` only |
| `Logger` (Kermit) | `co.touchlab:kermit` | `core:network`, `core:observability` |
| `MockEngine` (`TestServer`, `testHttpClient`) | `ktor-client-mock` | `api` of `core:testing` |
| Retrofit, OkHttp interceptors in shared code | **not used**: Android-only | — |
| Chucker | `chucker` (`debugImplementation`) | `:androidApp` only ([ADR 0006](../../../docs/adr/0006-android-only-libraries-in-the-android-shell.md)) |
| Inspectra | `inspectra-ktor` in debug, `inspectra-ktor-noop` in release | `:androidApp` and `:composeApp` `iosMain` only ([ADR 0051](../../../docs/adr/0051-in-app-inspector.md)) |

---

## Principles

- **[Project] One client per host, built by `createHttpClient`.** Features never create an `HttpClient` ([HttpClient factory](#httpclient-factory)).
- **[Project] The envelope is unwrapped once,** in `safeApiCall`. Feature code never sees `BaseResponse` ([Envelope](#envelope-baseresponset)).
- **[Project] Every call goes through `safeApiCall` / `safeRawApiCall`,** which turn every outcome into `Result<T, DataError.Remote>` ([safeApiCall](#safeapicall)).
- **[Project] The env values are read once,** in `NetworkConfig.from(CoreNetworkEnvironment(…))`, called from the Koin provider.
- **[Project] Never gate a request on connectivity.** The request itself is the check ([Connectivity](#connectivity)).

---

## Module contents

```text
core/network/src/commonMain/kotlin/<base package>/core/network/
├── HttpClientFactory.kt        createHttpClient(...)
├── NetworkConfig.kt            data class + from(CoreNetworkEnvironment) (the only env reader): baseUrl, clientId, logLevel, certificatePins
├── envelope/BaseResponse.kt    BaseResponse<T>, ErrorResponse, ErrorDetailResponse, TokenResponse
├── envelope/ErrorDisplayResponse.kt    the sheet the backend fills in, mapped to `ErrorNotice`
├── TokenProvider.kt            interface for the Auth plugin (implemented by whoever owns authentication)
├── LoginExpiry.kt              tells the shell that the login is over
├── SafeApiCall.kt              safeApiCall, safeRawApiCall, Int.toNetworkError(), expect platformNetworkError
├── engine/PlatformEngine.kt    expect createPlatformEngine(config): OkHttp / Darwin, pinning when certificatePins is set
├── header/HeaderProvider.kt    fun interface HeaderProvider, CommonHeaders plugin, HttpHeaderNames
├── header/HeaderProviders.kt   built-in providers, DeviceInfo, expect currentLanguageTag() / currentDeviceInfo()
├── connectivity/               ConnectivityObserver, ConnectivityStatus
└── di/CoreNetworkModule.kt     NetworkConfig, DeviceInfo, HttpClient

core/network/src/{androidMain,iosMain}/kotlin/<base package>/core/network/
├── PlatformNetworkError.*.kt   actual platformNetworkError()
├── engine/PlatformEngine.*.kt  OkHttp / Darwin (+ pinning)
├── header/PlatformInfo.*.kt    actual currentLanguageTag() / currentDeviceInfo()
├── connectivity/ConnectivityObserverImpl.kt   one class per platform
└── di/PlatformNetworkBindings.*.kt            httpClientEngine(): OkHttp / Darwin
```

---

## HttpClient factory

```kotlin
// core/network — HttpClientFactory.kt (live code, abridged: KDoc and imports)
fun createHttpClient(
    engine: HttpClientEngine,
    config: NetworkConfig,
    headerProviders: List<HeaderProvider>,
    tokens: TokenProvider,
    logger: Logger,
    versionSupport: VersionSupport = VersionSupport(),
    loginExpiry: LoginExpiry = LoginExpiry(),
): HttpClient = HttpClient(engine) {
    // Non-2xx throws ResponseException, which safeApiCall maps. A redirect from our own API is a bug: surface it.
    expectSuccess = true
    followRedirects = false
    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, _ ->
            if (cause is ResponseException && cause.response.status == HttpStatusCode.UpgradeRequired) versionSupport.onUpdateRequired()
        }
    }

    install(ContentNegotiation) { json(NetworkJson) }
    installTimeouts()
    installRetry()
    install(Auth) {
        bearer {
            loadTokens { tokens.current() }
            refreshTokens {
                // Without old tokens the user wasn't logged in, so there is no login to expire.
                tokens.refresh().also { new -> if (new == null && oldTokens != null) loginExpiry.onExpired() }
            }
        }
    }
    install(CommonHeaders) { providers = headerProviders }
    installLogging(logger, config.logLevel)
    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }
}

/** Only system failures (5xx, I/O), only idempotent methods: never 4xx, never POST/PATCH. */
internal fun HttpClientConfig<*>.installRetry(maxRetries: Int = HttpClientDefaults.MAX_RETRIES) = install(HttpRequestRetry) {
    // … retryIf, retryOnExceptionIf, exponentialDelay
}

/** Lenient on purpose: new or missing backend fields must not break older app versions. */
internal val NetworkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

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

- **[Ktor]** `logger` is Kermit's `Logger`; `KtorLogger` is the import alias for `io.ktor.client.plugins.logging.Logger`. HTTP traffic is logged through Kermit with the tag `Network`.
- **[Project]** `level` comes from the environment: dev `BODY`, qa `HEADERS`, prod `NONE` (**kmp-build-logic** [Environments](../kmp-build-logic/SKILL.md#environments-dev--qa--prod)). `Authorization` and `X-Client-Id` are always sanitized.
- **[Ktor]** Retries only for idempotent methods and only on 5xx or I/O failures, with exponential back-off. Never on 4xx, never on POST/PATCH, never on cancellation.
- **[Project]** The `Auth` plugin owns `Authorization`, including refresh after a 401. It is single-flight: concurrent 401s share one `TokenProvider.refresh()` call and every request retries with the new token (`TokenRefreshTest`, JVM + iOS).

Wiring:

```kotlin
// core/network — di/CoreNetworkModule.kt (live code, abridged: imports and the class KDoc)
@Module
@ComponentScan("<base package>.core.network")
@Configuration
class CoreNetworkModule {
    /** The only place the app's [EnvironmentConfig] is read for networking. */
    @Single
    fun networkConfig(@Provided environment: EnvironmentConfig): NetworkConfig = NetworkConfig.from(CoreNetworkEnvironment(environment))

    /** The OS and model from the platform; the app version from [AppInfo], never read from the platform a second time. */
    @Single
    fun deviceInfo(appInfo: AppInfo): DeviceInfo = currentDeviceInfo(appVersion = appInfo.version)

    /** The app's one [HttpClient], built by [createHttpClient] with every bound [HeaderProvider]. */
    @Single
    fun httpClient(
        engine: HttpClientEngine,
        config: NetworkConfig,
        headerProviders: List<HeaderProvider>,
        tokens: TokenProvider,
        logger: Logger,
        versionSupport: VersionSupport,
        loginExpiry: LoginExpiry,
    ): HttpClient = createHttpClient(engine, config, headerProviders, tokens, logger, versionSupport, loginExpiry)
}
```

```kotlin
// core/network — NetworkConfig.kt (live code, abridged: KDoc)
data class NetworkConfig(
    /** Absolute, ending with `/`; endpoint paths are relative. */
    val baseUrl: String,
    val clientId: String,
    val logLevel: LogLevel,
    /** SHA-256 SPKI pins (`sha256/…`) for the base URL host. Empty means no pinning; ship at least two when enabled. */
    val certificatePins: List<String> = emptyList(),
) {
    companion object
}

internal fun NetworkConfig.Companion.from(environment: CoreNetworkEnvironment): NetworkConfig = NetworkConfig(
    baseUrl = environment.baseUrl,
    clientId = environment.clientId,
    logLevel = parseLogLevel(environment.httpLogLevel),
    certificatePins = parseCertificatePins(environment.certPins),
)

internal fun parseLogLevel(value: String): LogLevel = LogLevel.entries.firstOrNull { it.name == value }
    ?: error("Unknown HTTP_LOG_LEVEL \"$value\"; use one of ${LogLevel.entries.joinToString()}")
```

- **[KMP] The engine is the only platform part,** bound by `httpClientEngine` in `di/PlatformNetworkBindings.<platform>.kt`: Darwin on iOS (`createPlatformEngine(config)`), OkHttp on Android with the interceptors the app shell binds:

```kotlin
// core/network — di/PlatformNetworkBindings.android.kt (live code)
@Single
fun httpClientEngine(config: NetworkConfig, interceptors: List<Interceptor>): HttpClientEngine = createOkHttpEngine(config, interceptors)
```

- **[Project]** `List<okhttp3.Interceptor>` is the Android shell's hook ([ADR 0006](../../../docs/adr/0006-android-only-libraries-in-the-android-shell.md)): it is empty, except in `:androidApp` debug builds, where `NetworkInspectionModule` binds Chucker ([Inspecting traffic](#inspecting-traffic)). Shared modules never bind an `Interceptor`; request behavior is a Ktor plugin, so it runs on iOS too. `OkHttpEngineTest` proves a bound interceptor sees every request.
- **[Project]** Tests build the production client with `testHttpClient(server, scope)` on a `TestServer` (`core:testing`): a `MockEngine` on the test scheduler, so retry back-off runs in virtual time (**kmp-integration-testing** [Remote data source + TestServer](../kmp-integration-testing/SKILL.md#remote-data-source--testserver)).
- **[Project]** `TokenProvider` (`suspend fun current(): BearerTokens?`, `suspend fun refresh(): BearerTokens?`, `null` = signed out) lives in `core:network`. Its implementation (tokens in `SecureStore`, single-flight refresh against the backend) belongs to whoever owns authentication, because `core:network` may only depend on `core:common`. Until then `:composeApp` binds `SignedOutTokenProvider` (no `Authorization` header); an auth feature replaces it.
- **[Project]** `NetworkConfig` is built from the module's generated `CoreNetworkEnvironment` (**kmp-build-logic** [Environments](../kmp-build-logic/SKILL.md#environments-dev--qa--prod), ADR 0024) **once, in the Koin provider function**. Nothing else reads it. The keys are `<ENV>_CORE_NETWORK_BASE_URL_STRING`, `<ENV>_CORE_NETWORK_CLIENT_ID_STRING`, `<ENV>_CORE_NETWORK_HTTP_LOG_LEVEL_STRING` and `<ENV>_CORE_NETWORK_CERT_PINS_STRING`; an unknown log level or a malformed pin list fails at startup. A new env key also needs a value per environment in `env.properties` and a GitHub Variable or Secret for CI.
- **[Project]** No client-side circuit breaker, and no "is connected?" check before a request. Let the request fail and map the exception. Both cause more harm than good on a client ([ADR 0004](../../../docs/adr/0004-network-config-and-storage-patterns.md)).

### More than one backend host

**[Project]** One client per host. The default client is a plain `HttpClient`. Another host gets a type of its own, holding a client built by the same factory with a different `baseUrl`, so it is injected by type and no qualifier names it (**kmp-di-koin**):

```kotlin
// Illustrative, not in this project
// NetworkConfig gets `val authBaseUrl: String`, read in from() as CoreNetworkEnvironment.authBaseUrl (<ENV>_CORE_NETWORK_AUTH_BASE_URL_STRING)
class AuthHttpClient(val client: HttpClient)

@Single
fun authHttpClient(engine: HttpClientEngine, config: NetworkConfig, headerProviders: List<HeaderProvider>, tokens: TokenProvider, logger: Logger): AuthHttpClient =
    AuthHttpClient(createHttpClient(engine, config.copy(baseUrl = config.authBaseUrl), headerProviders, tokens, logger))
```

- **[Project]** The remote data source that needs it asks for `auth: AuthHttpClient` and calls `auth.client`.
- **[Project]** Pinning applies to the base URL host only, so a pinned second host needs its own engine. Never build absolute URLs by string concatenation in a data source.

### Sending a file

**[Project]** `fileBody` ([ADR 0038](../../../docs/adr/0038-files.md)) turns a request into a form with one file, read from the disk while it is sent. The remote data source passes the progress on, and the repository method stays a `suspend` function that returns a `Result`:

```kotlin
// Illustrative, not in this project
suspend fun sendPhoto(photo: LocalFile, onProgress: (Float) -> Unit): EmptyResult<DataError.Remote> =
    safeApiCall { client.post(ProfileResource.Photo()) { fileBody(photo, name = "photo", onProgress = onProgress) } }
```

- **[Project]** Cancel an upload by cancelling its coroutine. Check the size before sending (`PickedFiles.keep`); the server's own limit arrives as `PAYLOAD_TOO_LARGE`.
- **[Project]** An upload is never retried on its own. Give the request a key when the server must not save it twice (ADR 0027).
- **[Project]** At the log levels `BODY` and `ALL` an upload isn't logged at all: Ktor would copy the whole file into memory first. A download neither.

### Receiving a file

**[Project]** `FileDownloads` ([ADR 0043](../../../docs/adr/0043-receiving-files.md)) writes the answer of a request to the app's cache while it arrives and returns a `LocalFile`:

```kotlin
// Illustrative, not in this project
suspend fun downloadInvoice(id: Long, onProgress: (Float) -> Unit): Result<LocalFile, DataError> =
    downloads.save("invoice-$id.pdf", maxSizeBytes = MAX_BYTES) { client.prepareGet(InvoiceResource.Pdf(id)) { fileDownload(onProgress) } }
```

- **[Project]** Always mark the request with `fileDownload`: without it the request times out as a whole, and a log level with bodies reads the file into memory. A public file on another host goes through `downloads.savePublicFile(url, …)`, which sends no token.
- **[Project]** Cancel a download by cancelling its coroutine; nothing of it stays. It starts again from the beginning.
- **[Project]** `onProgress` isn't called while the server doesn't say how large the file is: show an indeterminate bar until the first call.
- **[Project]** The file is deleted after a day. Hand it to the user with `ExternalActions.openFile` or `shareFile`, or copy what the app must keep.

### Images and other public files

**[Project]** `MediaHttpClient` ([ADR 0037](../../../docs/adr/0037-images.md)) is the client for files on hosts that aren't the backend. It shares the engine and log with the API's client, gives up sooner on a silent host (`MediaClientDefaults`), follows redirects, and sends no token and none of the app's headers. `AppImages` (`:composeApp`) gives it to Coil. Never load a stranger's URL with the API's `HttpClient`: that host would get the user's token.

---

## Envelope: `BaseResponse<T>`

**[Project]** The backend wraps every response in one JSON shape. It is modeled once, in `core:network`, and **unwrapped once**, in `safeApiCall`. Feature code never sees the envelope.

```json
{ "success": true, "payload": { … }, "timeStamp": "…", "correlationId": "…",
  "token": { "accessToken": "…", "accessTokenExp": 0, "refreshToken": "…", "refreshTokenExp": 0 },
  "errors": { "code": "VALIDATION_ERROR", "details": [ { "message": "…", "type": "username" } ],
    "display": { "title": "…", "description": "…", "imageUrl": "https://…",
      "primary": { "label": "…", "action": "retry" },
      "secondary": { "label": "…", "action": "open_url", "target": "https://…" } } } }
```

```kotlin
// core/network — envelope/BaseResponse.kt (live code, abridged: KDoc)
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
    @SerialName("display") val display: ErrorDisplayResponse? = null,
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

@PublishedApi
internal fun BaseResponse<*>.toApiError(fallbackCode: String): DataError.Api = DataError.Api(
    code = errors?.code ?: fallbackCode,
    message = errors?.details?.mapNotNull { it.message?.takeIf(String::isNotBlank) }?.joinToString(DETAIL_SEPARATOR)?.ifEmpty { null },
    fieldErrors = errors?.details.orEmpty().mapNotNull { it.toFieldError() },
    correlationId = correlationId,
    notice = errors?.display?.toNotice(),
)

/** A detail names an input when its `type` is set; a blank message counts as none, so the form falls back to its own text. */
private fun ErrorDetailResponse.toFieldError(): DataError.Api.FieldError? =
    type?.takeIf { it.isNotBlank() }?.let { DataError.Api.FieldError(field = it, message = message?.takeIf(String::isNotBlank)) }
```

- **[Project]** Every envelope field has a default, so a partial or empty body still parses.
- **[Project]** Success means `success == true && errors == null`. A `payload` of `null` is valid only for `Unit` endpoints.
- **[Project]** `errors.display` is optional: what the backend wants the user to read, shown as a sheet by `ErrorPresenter` (**kmp-error-handling**, "Which error UI when"). `action` is `dismiss`, `retry`, `open_url` or `deep_link` (the last two with a `target`); an unknown action or a missing target only closes the sheet, and a picture that isn't `https` is left out. A block without a title and a description is ignored. A backend with other names changes only `ErrorDisplayResponse.kt`.
- **[Kotlin]** `toApiError` is `@PublishedApi internal` because the inline `safeApiCall` calls it.
- **[Project]** If a project's backend has **no** envelope, delete `envelope/` and use `safeRawApiCall` everywhere. That is the only place to change.

---

## safeApiCall

**[Project]** Remote data source **implementations** call it (**kmp-data-layer**). It turns every outcome of an HTTP call into `Result<T, DataError.Remote>`:

```kotlin
// core/network — SafeApiCall.kt (live code)
/** Envelope endpoints: returns the unwrapped payload, or the envelope's error as [DataError.Api] (kmp-network skill, "safeApiCall" section). */
suspend inline fun <reified T> safeApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> =
    safeRawApiCall<BaseResponse<T>> { request() }.flatMap { envelope ->
        val payload = envelope.payload ?: (Unit as? T)
        val succeeded = envelope.success && envelope.errors == null
        when {
            succeeded && payload != null -> Result.Success(payload)

            // The backend said "success" but sent no payload for an endpoint that needs one.
            succeeded -> Result.Failure(unreadableResponse(typeOf<T>(), cause = null))

            else -> Result.Failure(envelope.toApiError(fallbackCode = ApiErrorCodes.UNSUCCESSFUL))
        }
    }

/** Endpoints without the envelope (third-party APIs, or a backend without one). */
suspend inline fun <reified T> safeRawApiCall(crossinline request: suspend () -> HttpResponse): Result<T, DataError.Remote> = remoteCall { request().body<T>() }

/** The error boundary: every failure of [block] becomes a [DataError], by design. */
@Suppress("TooGenericExceptionCaught", "SwallowedException")
@PublishedApi
internal suspend inline fun <reified T> remoteCall(crossinline block: suspend () -> T): Result<T, DataError.Remote> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: ResponseException) {
    // 3xx/4xx/5xx, because expectSuccess = true. A readable error envelope wins over the bare status.
    Result.Failure(e.response.envelopeErrorOrNull() ?: e.response.status.value.toNetworkError())
} catch (e: HttpRequestTimeoutException) {
    Result.Failure(DataError.Network.REQUEST_TIMEOUT)
} catch (e: ContentConvertException) {
    // Ktor wraps JSON failures (JsonConvertException), so SerializationException alone misses them.
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: SerializationException) {
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: NoTransformationFoundException) {
    // Not JSON at all, such as a proxy's HTML page with a 200.
    Result.Failure(unreadableResponse(typeOf<T>(), e))
} catch (e: Exception) {
    Result.Failure(e.reportedNetworkError())
}

/**
 * The error envelope of a failed response, or null when the body isn't one (proxy HTML, empty body). Never for a 426: an
 * envelope is the server's final answer, and a write that was refused for the app's version has to wait for the update.
 */
@Suppress("TooGenericExceptionCaught", "SwallowedException") // any parse failure means "not an envelope"
internal suspend fun HttpResponse.envelopeErrorOrNull(): DataError.Api? = try {
    body<BaseResponse<JsonElement>>().takeIf { it.errors != null && status != HttpStatusCode.UpgradeRequired }
        ?.toApiError(fallbackCode = ApiErrorCodes.HTTP_PREFIX + status.value)?.copy(needsLogin = status == HttpStatusCode.Unauthorized)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

@Suppress("CyclomaticComplexMethod") // one branch per documented status
internal fun Int.toNetworkError(): DataError.Network = when (this) {
    HttpStatus.BAD_REQUEST -> DataError.Network.BAD_REQUEST
    HttpStatus.UNAUTHORIZED -> DataError.Network.UNAUTHORIZED
    HttpStatus.FORBIDDEN -> DataError.Network.FORBIDDEN
    HttpStatus.NOT_FOUND -> DataError.Network.NOT_FOUND
    HttpStatus.REQUEST_TIMEOUT -> DataError.Network.REQUEST_TIMEOUT
    HttpStatus.CONFLICT -> DataError.Network.CONFLICT
    HttpStatus.PAYLOAD_TOO_LARGE -> DataError.Network.PAYLOAD_TOO_LARGE
    HttpStatus.UPDATE_REQUIRED -> DataError.Network.UPDATE_REQUIRED
    HttpStatus.TOO_MANY_REQUESTS -> DataError.Network.TOO_MANY_REQUESTS
    HttpStatus.SERVICE_UNAVAILABLE -> DataError.Network.SERVICE_UNAVAILABLE
    in HttpStatus.SERVER_ERRORS -> DataError.Network.SERVER_ERROR
    else -> DataError.Network.UNKNOWN
}

/** Connectivity and timeout failures differ per engine: `java.net` on Android, `NSURLErrorDomain` on iOS. */
internal expect fun Exception.platformNetworkError(): DataError.Network

/** Codes this client invents when the backend gave none. */
internal object ApiErrorCodes {
    const val UNSUCCESSFUL: String = "UNSUCCESSFUL"
    const val HTTP_PREFIX: String = "HTTP_"
}

internal object HttpStatus {
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val REQUEST_TIMEOUT = 408
    const val CONFLICT = 409
    const val PAYLOAD_TOO_LARGE = 413
    const val UPDATE_REQUIRED = 426
    const val TOO_MANY_REQUESTS = 429
    const val SERVICE_UNAVAILABLE = 503
    val SERVER_ERRORS = 500..599
}
```

- **[Kotlin]** `CancellationException` is always rethrown, never turned into a `Result` (**kmp-error-handling**).
- **[Project]** This is the error boundary, so the broad `catch (e: Exception)` is deliberate and suppressed with a reason; nowhere else in a feature catches HTTP exceptions.
- **[Project]** What should never happen is reported (`UnexpectedNetworkFailures.kt`, [ADR 0029](../../../docs/adr/0029-reporting-unexpected-failures.md)): `unreadableResponse(type, cause)` reports an `UnreadableResponseException` with the expected type and no response text, and `reportedNetworkError()` reports an exception that isn't an I/O failure. Offline, timeouts and HTTP statuses are never reported.

Usage, inside a data source implementation:

```kotlin
// articles — remote/ArticleRemoteDataSourceImpl.kt: no envelope
override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
    client.get(Articles(limit = limit, offset = offset))
}

// Illustrative — an envelope endpoint without a payload: EmptyResult<DataError.Remote>
override suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote> =
    safeApiCall<Unit> { client.post(Comments()) { setBody(request) } }
```

### A version the server no longer supports

**[Project]** The server answers 426 to an app version that is too old; it reads the version from `X-Device-Info`. The client reports that to `VersionSupport`, and the shell shows `UpdateSheet`, which only leads to the store ([ADR 0049](../../../docs/adr/0049-update-required.md)). A feature does nothing for it. The call itself fails with `UPDATE_REQUIRED`, also when the body is an envelope, and that counts as transient: a queued write is kept and sent after the update.

### A login that expires

**[Project]** When the server refuses the tokens and `TokenProvider.refresh()` has no new ones, the client reports it to `LoginExpiry`. The shell returns to the start route and shows a message ([ADR 0050](../../../docs/adr/0050-login-expired.md)). A feature does nothing for it. What whoever writes the sign-in has to know:

1. `refresh()` returns `null` only when the server says the login is over, and forgets the stored tokens. Without a connection it throws what the request threw, and the user stays logged in.
2. The data stays on the phone until the next login. When **someone else** logs in, call `UserData.removeAll()` **before** storing the new tokens.
3. A write that fails with 401 waits for the next login, with or without an error envelope (`DataError.Api.needsLogin`), and is sent after it (**kmp-data-layer** [Offline writes](../kmp-data-layer/SKILL.md#offline-writes)).
4. Signing out is `UserData.removeAll()`. It also clears the tokens the client holds in memory.

### Platform actuals

**[KMP]** `platformNetworkError()` is the one `expect` in `safeRawApiCall`: on Android it maps `java.net` exceptions, on iOS the `NSError` inside `DarwinHttpRequestException`, to `NO_INTERNET` / `REQUEST_TIMEOUT` (anything else is `UNKNOWN`). Checking only Kotlin types on iOS would report a lost connection as `UNKNOWN`. Both actuals have tests (`PlatformNetworkErrorTest` in `androidHostTest` and `iosTest`). Full detail: [references/platform-actuals.md](references/platform-actuals.md).

---

## Headers

**[Project]** Every request carries the same set of app headers. They come from `HeaderProvider`s, which a small client plugin applies. Each provider owns one header, so adding a header means adding one class, and the plugin never changes.

```kotlin
// core/network — header/HeaderProvider.kt (live code, abridged: KDoc)
fun interface HeaderProvider {
    /** The header to add, or null to skip it for this request. Called per request. */
    suspend fun provide(): Pair<String, String>?
}

class CommonHeadersConfig {
    var providers: List<HeaderProvider> = emptyList()
}

val CommonHeaders: ClientPlugin<CommonHeadersConfig> = createClientPlugin(name = "CommonHeaders", createConfiguration = ::CommonHeadersConfig) {
    val providers = pluginConfig.providers
    onRequest { request, _ ->
        providers.forEach { provider ->
            val (name, value) = provider.provide() ?: return@forEach
            if (value.isNotBlank() && !request.headers.contains(name)) request.headers.append(name, value)
        }
    }
}

object HttpHeaderNames {
    const val CLIENT_ID: String = "X-Client-Id"
    const val REQUEST_ID: String = "X-Request-Id"
    const val DEVICE_INFO: String = "X-Device-Info"
}
```

Built-in providers live in `core:network` (`header/HeaderProviders.kt`):

| Provider | Header | Value |
| --- | --- | --- |
| `AcceptLanguageHeaderProvider` | `Accept-Language` | the language the UI shows, read **per request**: the device tag (`expect fun currentLanguageTag()`) when the app ships its language, else the default (`AppLanguage.uiLocaleTag`, `core:common`), so server text matches the screens |
| `ClientIdHeaderProvider` | `X-Client-Id` | `NetworkConfig.clientId` (per environment) |
| `RequestIdHeaderProvider` | `X-Request-Id` | `Uuid.random()` per request, to match client and server logs |
| `DeviceInfoHeaderProvider` | `X-Device-Info` | JSON of `DeviceInfo(platform, osVersion, model, appVersion)`, encoded once |

- **[Project]** `AcceptLanguageHeaderProvider` and `RequestIdHeaderProvider` are plain `@Single` classes. `ClientIdHeaderProvider(config: NetworkConfig)` and `DeviceInfoHeaderProvider(deviceInfo: DeviceInfo)` are `@Single` classes too, built from injected values. A header provider is never a provider function: two functions of one type are one Koin key app-wide, so the list would silently lose a header (**kmp-di-koin**). The `httpClient` provider collects them all through its `List<HeaderProvider>` parameter.
- **[KMP]** `DeviceInfo` takes the OS and model from `currentDeviceInfo` (platform `actual`s) and the app version from the injected `AppInfo` (`core:common`), whose one binding in `core:observability` reads the package manager (Android) or `CFBundleShortVersionString` (iOS). The version is read once, never from config.
- **[Project]** A header already set on the request (by a data source) is never overridden, and blank values are skipped.
- **[Project] `Authorization` is never a header provider.** The `Auth` plugin owns it, including refresh.
- **[Project]** A header the backend requires on every call is a provider. A header for one endpoint is set in that data source's request builder.
- **[Project]** Header names live in `HttpHeaderNames` (custom) or Ktor's `HttpHeaders` (standard). No string literals at call sites.
- **[Project]** Sensitive headers are listed in the `Logging` plugin's `sanitizeHeader`. Add new secret headers there in the same change.

### Token rotation through the envelope (optional)

Some backends return a fresh `token` inside any envelope (sliding sessions). When yours does, a second client plugin reads it in `onResponse` and hands it to the auth owner, which writes it to `SecureStore` (never DataStore). `TokenProvider` has no write method, so the plugin takes a callback:

```kotlin
// Illustrative — a recipe, not built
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

- **[Project]** Install it in `createHttpClient` (with `onToken` passed in) only when the backend rotates tokens this way.
- **[Ktor]** A response body can be read more than once (`envelopeErrorOrNull` reads it again after `ResponseException`, covered by `SafeApiCallTest`), so the data source still gets the body after this plugin. Add a `TestServer` test that the token is captured and the payload still arrives.

---

## Resources

**[Project]** Every request URL comes from a typed resource: an `internal`, `@Serializable` class with Ktor's `@Resource` path ([ADR 0016](../../../docs/adr/0016-type-safe-requests-with-ktor-resources.md)). `createHttpClient` installs the `Resources` plugin, so the compiler checks paths, path parameters and query parameters. Resources live **per feature**, in the feature's data module (`remote/resource/`, one file per top-level resource named after it). There is no global routes object.

```kotlin
// articles — remote/resource/Articles.kt
@Serializable
@Resource("v4/articles/")
internal class Articles(
    val limit: Int? = null,
    val offset: Int? = null,
)

// Illustrative — a sub-path with a path parameter is a nested resource
@Serializable
@Resource("articles/")
internal class Comments(val page: Int? = null) {
    @Serializable
    @Resource("{commentId}")
    class ById(val parent: Comments = Comments(), val commentId: Long)
}
```

Calls use the typed overloads from `io.ktor.client.plugins.resources`:

```kotlin
client.get(Articles(limit = 20, offset = 0))               // GET v4/articles/?limit=20&offset=0
client.post(Comments()) { setBody(request) }               // headers and bodies stay on the request builder
client.delete(Comments.ById(commentId = 7))                // DELETE articles/7
```

- **[Project]** Paths are relative (no leading `/`) and `NetworkConfig.baseUrl` is absolute and ends with `/`: a request resolves under the base URL, its own path included (`https://host/api/` + `v4/articles/`). `ResourcesTest` pins that.
- **[Project]** Write the trailing slash exactly as the API serves the path. The client follows no redirects, so a wrong one fails instead of costing a round trip.
- **[Ktor]** Query parameters are constructor properties in the order the API documents them; optional ones default to `null` and are left out of the URL. Path parameters are properties named in `{}`. Values are URL-encoded for you: never build a path or query by string concatenation.
- **[Project]** Never import `get`, `post`, `parameter`, `url` and the other string-URL builders from `io.ktor.client.request` in a data module, never declare a resource outside a data module's `remote.resource` package, and never make one public. `NetworkRequestsTest` (Konsist) fails `check` on each.
- **[Project]** A second backend host uses the same resource shape with its own client ([More than one backend host](#more-than-one-backend-host)).
- **[Project]** Every resource has a URL test with `href(resource)` from `core:testing` (**kmp-integration-testing** [Asserting URLs](../kmp-integration-testing/SKILL.md#asserting-urls)).

---

## Connectivity

```kotlin
// core/network — connectivity/ConnectivityObserver.kt (live code, abridged: KDoc)
enum class ConnectivityStatus { AVAILABLE, UNAVAILABLE, UNKNOWN }

interface ConnectivityObserver {
    /** Starts at [ConnectivityStatus.UNKNOWN], which means "assume online". */
    val status: StateFlow<ConnectivityStatus>
}
```

- **[KMP]** Android (`androidMain`): `ConnectivityManager.registerDefaultNetworkCallback`, `AVAILABLE` only with `NET_CAPABILITY_INTERNET` **and** `NET_CAPABILITY_VALIDATED`, `UNAVAILABLE` on `onLost` / `onUnavailable`. iOS (`iosMain`): `nw_path_monitor` on a background dispatch queue, `AVAILABLE` when the path is `satisfied`.
- **[Project]** Each is a separate `@Single ConnectivityObserverImpl` class behind the common interface, not `expect`/`actual`. Both run in `callbackFlow`, `.conflate()` (a status: only the latest matters) and `.distinctUntilChanged()`, and become a `StateFlow` with `stateIn(appScope, SharingStarted.Eagerly, UNKNOWN)` on the injected `ApplicationScope`.
- **[Project] Use it for UI and scheduling only:** an offline banner, or triggering a refresh when the status goes back to `AVAILABLE`.
- **[Project] Never gate a request on it.** The status lags behind reality, and "connected" doesn't mean the API is reachable (captive portals, VPNs). The request itself is the only reliable check, and `safeApiCall` reports `NO_INTERNET` correctly.
- **[Project]** ViewModels reach it through a use case, never directly: presentation may not depend on `core:network`. Nothing uses it yet; the first feature that needs it adds an `ObserveConnectivityUseCase` in a shared `domain:<name>` module, with the `ConnectivityObserver` adapter in a shared `data:<name>` module (**kmp-module-structure**).

---

## Certificate pinning (optional, per app)

Off by default. Turn it on when the app's threat model asks for it, and only for hosts you control.

```kotlin
// core/network — engine/PlatformEngine.android.kt (live code); iOS: Darwin.create { handleChallenge(CertificatePinner.Builder()…build()) }
internal fun createOkHttpEngine(config: NetworkConfig, interceptors: List<Interceptor>): HttpClientEngine = OkHttp.create {
    interceptors.forEach(::addInterceptor)
    if (config.certificatePins.isNotEmpty()) {
        config {
            certificatePinner(CertificatePinner.Builder().add(config.pinnedHost, *config.certificatePins.toTypedArray()).build())
        }
    }
}
```

- **[Project]** Pins come from `<ENV>_CORE_NETWORK_CERT_PINS_STRING`, parsed once by `parseCertificatePins` in `NetworkConfig.from()`: `none` turns pinning off (the build rejects blank values), otherwise at least two comma-separated SHA-256 SPKI pins (`sha256/<base64>`). A malformed value or a single pin fails at startup, so a typo never ships as "no pinning" (`NetworkConfigTest`). Get a pin with `openssl s_client -connect host:443 | openssl x509 -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | base64`.
- **[Project]** Always ship **at least two pins** (current + backup key), or a certificate rotation bricks every installed app.
- **[KMP]** The engine applies them for the base URL host only (`pinnedHost`). Android uses OkHttp's `CertificatePinner`; iOS uses Ktor's Darwin `io.ktor.client.engine.darwin.certificates.CertificatePinner` through `handleChallenge`.
- **[Project]** An empty pin list means "no pinning" (e.g. a local dev backend), never "trust everything".
- **[Project] Never** install a trust-all `TrustManager`, a hostname verifier that returns `true`, or an iOS challenge handler that accepts any certificate, not even in debug. Use a real certificate for the dev backend, or Android's `network_security_config` debug overrides for a local CA.


---

## Inspecting traffic

- **Android debug builds: Chucker.** Every call shows in a notification and in the Chucker app; `Authorization`, `X-Client-Id` and cookies are redacted (the same headers the HTTP log sanitizes; keep the two lists in step). `:androidApp` binds it in `src/debug/.../di/NetworkInspectionModule.kt` and adds the module in `<AppName>Application` with `module<NetworkInspectionModule>()`; `src/release` has an empty module of the same name, so release builds contain no Chucker classes.
- **Android, any proxy (Proxyman, Charles):** debug builds trust user-installed CAs through `<debug-overrides>` in `androidApp/src/debug/res/xml/network_security_config.xml` (merged in by `src/debug/AndroidManifest.xml`). Release builds have no network security config and trust the system CAs only.
- **Android and iOS debug builds: Inspectra** ([ADR 0051](../../../docs/adr/0051-in-app-inspector.md)). A floating button opens the calls of the app's `HttpClient` and lets you mock an answer. One `inspect(redact = …)` per platform, in `<AppName>Application` and the iOS `initKoin`; release builds get `inspectra-ktor-no-op`.
- **iOS, any proxy:** use a proxy (Proxyman or Charles) on the Mac running the simulator, plus the Kermit HTTP log (`<ENV>_CORE_NETWORK_HTTP_LOG_LEVEL_STRING`, `HEADERS` in dev).
- **[Project]** Certificate pinning rejects a proxy's certificate by design: leave the pins empty in the environment you inspect. Setup steps per platform: README, "Inspecting network traffic".

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| Retrofit interface + OkHttp interceptors | A Ktor `HttpClient` from `createHttpClient` + client plugins ([HttpClient factory](#httpclient-factory)) |
| OkHttp `Authenticator` / an auth interceptor | The `Auth` plugin + `TokenProvider` |
| A header interceptor | One `HeaderProvider` per header ([Headers](#headers)) |
| A global `ApiRoutes` / `HttpRoutes` object, or `<Feature>Endpoints` string constants | Per-feature `internal` resources ([Resources](#resources)) |
| `NetworkResult`, `runCatching`, `Result.Error` | `safeApiCall` / `safeRawApiCall` → `Result<T, DataError.Remote>` ([safeApiCall](#safeapicall)) |
| Checking `isConnected` before a request | Send it; `safeApiCall` reports `NO_INTERNET` ([Connectivity](#connectivity)) |
| `HttpLoggingInterceptor` | The `Logging` plugin with `sanitizeHeader`, level per environment |
| A trust-all `TrustManager` in debug builds | A real certificate, or `network_security_config` debug overrides ([Certificate pinning](#certificate-pinning-optional-per-app)) |
| `baseUrl + path` string concatenation, `parameter("limit", 20)` | A resource with a relative path + `defaultRequest { url(config.baseUrl) }` |
| Catching only `UnresolvedAddressException` on iOS | `NSURLErrorDomain` codes in the iOS `platformNetworkError` ([Platform actuals](#platform-actuals)) |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Resource | `internal class <ApiResource>` in `remote/resource/<ApiResource>.kt`, sub-paths nested | `Articles`, `Comments.ById` |
| Header provider | `<Purpose>HeaderProvider` | `RequestIdHeaderProvider` |
| Custom header name | `HttpHeaderNames.<NAME>` | `HttpHeaderNames.CLIENT_ID` |
| Env key | `<ENV>_CORE_NETWORK_<KEY>_STRING` | `DEV_CORE_NETWORK_BASE_URL_STRING` |
| Extra client type | `<Host>HttpClient` | `AuthHttpClient` (illustrative) |
| Client-invented error code | `ApiErrorCodes.<NAME>` | `ApiErrorCodes.UNSUCCESSFUL` |

---

## Checklist: a new endpoint

- [ ] Request body `<Action>Request` and response `<Name>Response` (+ nested `<Name>Dto`) are `internal @Serializable` with `@SerialName` everywhere (**kmp-data-layer** [Network models](../kmp-data-layer/SKILL.md#network-models)).
- [ ] The URL is a resource in `remote/resource/` with its query parameters as properties, called through the typed overload ([Resources](#resources)), and an `href` test pins it.
- [ ] The remote data source impl calls `safeApiCall` (envelope) or `safeRawApiCall` (no envelope) and returns `Result<…, DataError.Remote>` ([safeApiCall](#safeapicall)).
- [ ] Non-idempotent calls (POST/PATCH) are not retried. If the backend supports an idempotency key, send it as a header from the request builder ([HttpClient factory](#httpclient-factory)).
- [ ] Known backend error codes the feature reacts to are mapped in the repository (**kmp-error-handling** [Feature errors](../kmp-error-handling/SKILL.md#feature-errors-featurexdomain-business-failures-plus-wrapped-technical-ones)).
- [ ] A `TestServer` + `testHttpClient` test covers success, an error envelope (or the API's own error body), and a non-JSON error body, like `ArticleRemoteDataSourceImplTest` (**kmp-integration-testing**).
- [ ] A new header, base URL or env key: a `HeaderProvider`, a `NetworkConfig` field read in `NetworkConfig.from()`, a value per environment in `env.properties` and a GitHub Variable or Secret for CI; secret headers added to `sanitizeHeader` ([Headers](#headers)).
