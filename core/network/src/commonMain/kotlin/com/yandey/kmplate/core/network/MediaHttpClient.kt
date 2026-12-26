package com.yandey.kmplate.core.network

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.logging.LogLevel

/**
 * The client for images and other public files, on any host (ADR 0037). It is a type of its own, apart from the API's
 * [HttpClient], because those hosts are strangers: they never get the user's token or the app's own headers.
 */
class MediaHttpClient(
    /** Follows redirects, and returns a response of any status without throwing. */
    val client: HttpClient,
)

/** The API client's engine, timeouts, retries and log, and nothing that says who asks. The log never holds a file's bytes. */
fun createMediaHttpClient(
    engine: HttpClientEngine,
    config: NetworkConfig,
    logger: Logger,
): MediaHttpClient = MediaHttpClient(
    HttpClient(engine) {
        installTimeouts()
        installRetry()
        installLogging(logger, if (config.logLevel == LogLevel.NONE) LogLevel.NONE else LogLevel.INFO)
    },
)