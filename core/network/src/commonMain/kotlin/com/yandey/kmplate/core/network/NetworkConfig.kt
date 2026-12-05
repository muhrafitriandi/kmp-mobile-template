package com.yandey.kmplate.core.network

import io.ktor.client.plugins.logging.LogLevel

/** Everything the HTTP client needs per environment. Built from BuildKonfig once, in the DI provider (`CoreNetworkModule`). */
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

/**
 * The only place that reads BuildKonfig (`<ENV>_CORE_NETWORK_*` keys in env.properties or env vars).
 * To enable pinning, add `<ENV>_CORE_NETWORK_CERT_PINS_STRING` (comma-separated) and map it to [NetworkConfig.certificatePins] here.
 */
internal fun NetworkConfig.Companion.fromBuildKonfig(): NetworkConfig = NetworkConfig(
    baseUrl = BuildKonfig.BASE_URL,
    clientId = BuildKonfig.CLIENT_ID,
    logLevel = parseLogLevel(BuildKonfig.HTTP_LOG_LEVEL),
)

internal fun parseLogLevel(value: String): LogLevel = LogLevel.entries.firstOrNull { it.name == value }
    ?: error("Unknown HTTP_LOG_LEVEL \"$value\"; use one of ${LogLevel.entries.joinToString()}")