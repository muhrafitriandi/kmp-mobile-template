package com.yandey.kmplate.core.network.engine

import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.certificates.CertificatePinner

/** The Darwin engine (NSURLSession), pinning [NetworkConfig.certificatePins] when there are any and keeping no answers on the disk. */
internal actual fun createPlatformEngine(config: NetworkConfig): HttpClientEngine = Darwin.create {
    // Room is the cache (offline-first). NSURLSession would also keep the user's answers in a file of its own.
    configureSession { setURLCache(null) }
    if (config.certificatePins.isNotEmpty()) {
        handleChallenge(CertificatePinner.Builder().add(config.pinnedHost, *config.certificatePins.toTypedArray()).build())
    }
}