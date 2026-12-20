package com.yandey.kmplate.core.network

import io.ktor.client.plugins.logging.LogLevel

/** Everything the HTTP client needs per environment. Built from the app's environment once, in its binding (`core.network.di.networkConfig`). */
data class NetworkConfig(
    /** Absolute, ending with `/`; endpoint paths are relative. */
    val baseUrl: String,
    /** Sent as `X-Client-Id` on every request. */
    val clientId: String,
    /** How much of each request and response is logged. Headers are sanitized whatever the level. */
    val logLevel: LogLevel,
    /** SHA-256 SPKI pins (`sha256/…`) for the base URL host. Empty means no pinning; ship at least two when enabled. */
    val certificatePins: List<String> = emptyList(),
) {
    /** Lets the binding (`networkConfig`) add a factory that reads the environment. */
    companion object
}

/** The only place that reads this module's env values (`<ENV>_CORE_NETWORK_*` keys in env.properties or env vars). */
internal fun NetworkConfig.Companion.from(environment: CoreNetworkEnvironment): NetworkConfig = NetworkConfig(
    baseUrl = environment.baseUrl,
    clientId = environment.clientId,
    logLevel = parseLogLevel(environment.httpLogLevel),
    certificatePins = parseCertificatePins(environment.certPins),
)

internal fun parseLogLevel(value: String): LogLevel = LogLevel.entries.firstOrNull { it.name == value }
    ?: error("Unknown HTTP_LOG_LEVEL \"$value\"; use one of ${LogLevel.entries.joinToString()}")

/**
 * `<ENV>_CORE_NETWORK_CERT_PINS_STRING`: [PINNING_OFF], or at least two comma-separated SHA-256 SPKI pins (`sha256/<base64>`):
 * the current key and a backup, or a certificate rotation locks every installed app out. Anything else fails at startup,
 * so a typo never ships as "no pinning".
 */
internal fun parseCertificatePins(value: String): List<String> {
    if (value == PINNING_OFF) return emptyList()
    val pins = value.split(',').map { it.trim() }
    val invalid = pins.filterNot { CERTIFICATE_PIN.matches(it) }
    check(invalid.isEmpty()) { "Invalid CERT_PINS entries $invalid; expected \"$PINNING_OFF\" or sha256/<44 base64 chars>, comma-separated" }
    check(pins.size >= MIN_PINS) { "CERT_PINS has ${pins.size} pin; ship at least $MIN_PINS (current + backup) or \"$PINNING_OFF\"" }
    return pins
}

/** The `CERT_PINS` value that turns pinning off (blank env values are rejected by the build). */
internal const val PINNING_OFF = "none"

private const val MIN_PINS = 2
private val CERTIFICATE_PIN = Regex("sha256/[A-Za-z0-9+/]{43}=")