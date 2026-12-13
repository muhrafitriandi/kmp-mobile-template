package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.certificates.CertificatePinner

public actual fun createPlatformEngine(config: NetworkConfig): HttpClientEngine = Darwin.create {
    if (config.certificatePins.isNotEmpty()) {
        handleChallenge(CertificatePinner.Builder().add(config.pinnedHost, *config.certificatePins.toTypedArray()).build())
    }
}