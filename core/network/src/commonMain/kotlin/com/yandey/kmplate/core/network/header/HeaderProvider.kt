package com.yandey.kmplate.core.network.header

import io.ktor.client.plugins.api.createClientPlugin

/** Supplies one app header for every request. Adding a header means adding one provider; the plugin never changes. */
fun interface HeaderProvider {
    /** The header to add, or null to skip it for this request. Called per request. */
    suspend fun provide(): Pair<String, String>?
}

class CommonHeadersConfig {
    var providers: List<HeaderProvider> = emptyList()
}

/** Applies every [HeaderProvider]. A header already set on the request (by a data source) is never overridden; blank values are skipped. */
val CommonHeaders = createClientPlugin(name = "CommonHeaders", createConfiguration = ::CommonHeadersConfig) {
    val providers = pluginConfig.providers
    onRequest { request, _ ->
        providers.forEach { provider ->
            val (name, value) = provider.provide() ?: return@forEach
            if (value.isNotBlank() && !request.headers.contains(name)) request.headers.append(name, value)
        }
    }
}

/** Custom header names. Standard ones come from Ktor's `HttpHeaders`. */
object HttpHeaderNames {
    const val CLIENT_ID = "X-Client-Id"
    const val REQUEST_ID = "X-Request-Id"
    const val DEVICE_INFO = "X-Device-Info"
}