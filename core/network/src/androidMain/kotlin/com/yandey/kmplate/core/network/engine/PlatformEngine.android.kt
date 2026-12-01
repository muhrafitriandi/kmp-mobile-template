package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.CertificatePinner

actual fun createPlatformEngine(config: NetworkConfig): HttpClientEngine = OkHttp.create {
    if (config.certificatePins.isNotEmpty()) {
        config {
            certificatePinner(CertificatePinner.Builder().add(config.pinnedHost, *config.certificatePins.toTypedArray()).build())
        }
    }
}