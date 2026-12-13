package com.yandey.kmplate.core.network.header

import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin

/** Supplies one app header for every request. Adding a header means adding one provider; the plugin never changes. */
public fun interface HeaderProvider {
    /** The header to add, or null to skip it for this request. Called per request. */
    public suspend fun provide(): Pair<String, String>?
}

public class CommonHeadersConfig {
    public var providers: List<HeaderProvider> = emptyList()
}

/** Applies every [HeaderProvider]. A header already set on the request (by a data source) is never overridden; blank values are skipped. */
public val CommonHeaders: ClientPlugin<CommonHeadersConfig> = createClientPlugin(name = "CommonHeaders", createConfiguration = ::CommonHeadersConfig) {
    val providers = pluginConfig.providers
    onRequest { request, _ ->
        providers.forEach { provider ->
            val (name, value) = provider.provide() ?: return@forEach
            if (value.isNotBlank() && !request.headers.contains(name)) request.headers.append(name, value)
        }
    }
}

/** Custom header names. Standard ones come from Ktor's `HttpHeaders`. */
public object HttpHeaderNames {
    public const val CLIENT_ID: String = "X-Client-Id"
    public const val REQUEST_ID: String = "X-Request-Id"
    public const val DEVICE_INFO: String = "X-Device-Info"
}