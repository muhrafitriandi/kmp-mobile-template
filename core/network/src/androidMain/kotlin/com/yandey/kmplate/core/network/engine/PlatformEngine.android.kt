package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.CertificatePinner
import okhttp3.Interceptor

/** OkHttp with no interceptors. The app shell adds its own through [createOkHttpEngine]. */
internal actual fun createPlatformEngine(config: NetworkConfig): HttpClientEngine = createOkHttpEngine(config, interceptors = emptyList())

/**
 * The OkHttp engine with the app shell's [interceptors] (ADR 0006: Chucker in debug builds), added after Ktor's own
 * plugins, so they see the final request with every header.
 */
internal fun createOkHttpEngine(config: NetworkConfig, interceptors: List<Interceptor>): HttpClientEngine = OkHttp.create {
    interceptors.forEach(::addInterceptor)
    if (config.certificatePins.isNotEmpty()) {
        config {
            certificatePinner(CertificatePinner.Builder().add(config.pinnedHost, *config.certificatePins.toTypedArray()).build())
        }
    }
}