package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.http.Url

/**
 * OkHttp on Android, Darwin on iOS. Certificate pinning is applied only when [NetworkConfig.certificatePins] is not empty,
 * and only for the base URL host. Never replace it with a trust-all handler, not even in debug (kmp-network skill, "Certificate pinning" section).
 */
internal expect fun createPlatformEngine(config: NetworkConfig): HttpClientEngine

internal val NetworkConfig.pinnedHost: String get() = Url(baseUrl).host