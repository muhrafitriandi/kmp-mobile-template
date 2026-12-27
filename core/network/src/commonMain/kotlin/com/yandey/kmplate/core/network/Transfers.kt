package com.yandey.kmplate.core.network

import io.ktor.client.content.ProgressListener
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.util.AttributeKey

/** Ktor reports every few kilobytes; a screen needs a hundred steps at most. Without a known total there is nothing to report. */
internal fun oncePerPercent(onProgress: (Float) -> Unit): ProgressListener {
    var last = -1
    return ProgressListener { done, total ->
        val percent = if (total == null || total <= 0) return@ProgressListener else (done * PERCENT / total).toInt()
        // Lower than before: the request is being sent again.
        if (percent != last) {
            last = percent
            onProgress(percent.toFloat() / PERCENT)
        }
    }
}

/**
 * Keeps the log away from a file: to log a body Ktor copies it into memory first, and sends it from a scope that a
 * cancelled upload doesn't stop.
 */
internal fun HttpRequestBuilder.withoutBodyLog() = attributes.put(WithoutBodyLog, Unit)

internal val WithoutBodyLog = AttributeKey<Unit>("WithoutBodyLog")

private const val PERCENT = 100