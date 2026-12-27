package com.yandey.kmplate.core.network.download

import com.yandey.kmplate.core.network.oncePerPercent
import com.yandey.kmplate.core.network.withoutBodyLog
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.onDownload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders

/**
 * Makes the answer of this request a file for [FileDownloads.save]. [onProgress] gets the share that arrived, from 0 to 1,
 * once per percent; it isn't called while the server doesn't say how large the file is. A download takes as long as it
 * takes, so only a connection that stands still times out.
 */
fun HttpRequestBuilder.fileDownload(onProgress: (Float) -> Unit = {}) {
    headers[HttpHeaders.Accept] = ContentType.Any.toString()
    timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
    withoutBodyLog()
    onDownload(oncePerPercent(onProgress))
}