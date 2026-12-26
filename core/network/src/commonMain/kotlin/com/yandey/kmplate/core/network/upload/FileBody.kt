package com.yandey.kmplate.core.network.upload

import com.yandey.kmplate.core.common.file.LocalFile
import io.ktor.client.content.ProgressListener
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.http.ContentDisposition
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.quote
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Sends [file] as the form field [name], with [fields] before it (ADR 0038):
 * `safeApiCall { client.post(ProfileResource.Photo()) { fileBody(photo, onProgress = onProgress) } }`.
 *
 * The file goes from the disk to the network in small pieces, never into memory as a whole. [onProgress] gets the share
 * that was sent, from 0 to 1, once per percent. An upload takes as long as it takes, so only a connection that stands
 * still times out. Cancelling the coroutine stops it. Like every POST it is never repeated on its own.
 */
fun HttpRequestBuilder.fileBody(
    file: LocalFile,
    name: String = "file",
    fields: Map<String, String> = emptyMap(),
    onProgress: (Float) -> Unit = {},
) {
    val headers = Headers.build {
        append(HttpHeaders.ContentType, file.mimeType)
        append(HttpHeaders.ContentDisposition, "${ContentDisposition.Parameters.FileName}=${file.name.quote()}")
    }
    setBody(
        MultiPartFormDataContent(
            formData {
                fields.forEach { (key, value) -> append(key, value) }
                // Opened when it is sent, so a request sent again after a token refresh reads the file from its start.
                append(name, InputProvider(file.sizeBytes) { SystemFileSystem.source(Path(file.path)).buffered() }, headers)
            },
        ),
    )
    timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
    onUpload(oncePerPercent(onProgress))
}

/** Ktor reports every few kilobytes; a screen needs a hundred steps at most. */
private fun oncePerPercent(onProgress: (Float) -> Unit): ProgressListener {
    var last = -1
    return ProgressListener { sent, total ->
        val percent = if (total == null || total <= 0) return@ProgressListener else (sent * PERCENT / total).toInt()
        // Lower than before: the request is being sent again.
        if (percent != last) {
            last = percent
            onProgress(percent.toFloat() / PERCENT)
        }
    }
}

private const val PERCENT = 100