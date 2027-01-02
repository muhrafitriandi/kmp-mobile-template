package com.yandey.kmplate.core.network

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.network.header.CommonHeaders
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.network.header.HttpHeaderNames
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.resources.Resources
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import io.ktor.client.plugins.logging.Logger as KtorLogger

/** The app's HTTP client (kmp-network). The engine is the only platform part: [createPlatformEngine] in the app, `MockEngine` in tests. */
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
    // Typed URLs from @Resource classes (ADR 0016); they resolve under the defaultRequest base URL below.
    install(Resources)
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

/** Lenient on purpose: new or missing backend fields must not break older app versions. */
internal val NetworkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** The API's limits by default. One request as a whole has the same limit in every client. */
internal fun HttpClientConfig<*>.installTimeouts(connectMillis: Long = HttpClientDefaults.CONNECT_TIMEOUT_MS, socketMillis: Long = HttpClientDefaults.SOCKET_TIMEOUT_MS) =
    install(HttpTimeout) {
        connectTimeoutMillis = connectMillis
        socketTimeoutMillis = socketMillis
        requestTimeoutMillis = HttpClientDefaults.REQUEST_TIMEOUT_MS
    }

/** Only system failures (5xx, I/O), only idempotent methods: never 4xx, never POST/PATCH. */
internal fun HttpClientConfig<*>.installRetry(maxRetries: Int = HttpClientDefaults.MAX_RETRIES) = install(HttpRequestRetry) {
    retryIf(maxRetries) { request, response ->
        request.method in HttpClientDefaults.IDEMPOTENT_METHODS && response.status.value >= HttpClientDefaults.FIRST_SERVER_ERROR
    }
    retryOnExceptionIf(maxRetries) { request, cause ->
        request.method in HttpClientDefaults.IDEMPOTENT_METHODS && cause !is CancellationException
    }
    exponentialDelay(maxDelayMs = HttpClientDefaults.MAX_RETRY_DELAY_MS)
}

/** Into the app's [logger], without the headers that identify the user or the app. */
internal fun HttpClientConfig<*>.installLogging(logger: Logger, logLevel: LogLevel) = install(Logging) {
    val networkLogger = logger.withTag(HttpClientDefaults.LOG_TAG)
    this.logger = object : KtorLogger {
        override fun log(message: String) = networkLogger.d { message }
    }
    level = logLevel
    filter { request -> !logLevel.body || WithoutBodyLog !in request.attributes }
    sanitizeHeader { it == HttpHeaders.Authorization || it == HttpHeaderNames.CLIENT_ID }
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