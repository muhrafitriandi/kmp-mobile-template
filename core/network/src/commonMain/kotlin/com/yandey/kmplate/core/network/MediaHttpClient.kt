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

/**
 * The API client's engine and log, and nothing that says who asks. The log never holds a file's bytes. It gives up on a
 * silent host sooner than the API's client: one that doesn't answer holds up the other pictures from there, and the user
 * can do without a picture.
 */
fun createMediaHttpClient(
    engine: HttpClientEngine,
    config: NetworkConfig,
    logger: Logger,
): MediaHttpClient = MediaHttpClient(
    HttpClient(engine) {
        installTimeouts(MediaClientDefaults.CONNECT_TIMEOUT_MS, MediaClientDefaults.SOCKET_TIMEOUT_MS)
        installRetry(MediaClientDefaults.MAX_RETRIES)
        installLogging(logger, if (config.logLevel == LogLevel.NONE) LogLevel.NONE else LogLevel.INFO)
    },
)

internal object MediaClientDefaults {
    const val CONNECT_TIMEOUT_MS = 10_000L

    /** Between two pieces of a file, so a large one on a slow connection still arrives. */
    const val SOCKET_TIMEOUT_MS = 10_000L
    const val MAX_RETRIES = 1
}