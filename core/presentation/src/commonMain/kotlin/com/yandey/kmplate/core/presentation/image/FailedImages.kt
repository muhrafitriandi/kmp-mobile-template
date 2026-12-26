package com.yandey.kmplate.core.presentation.image

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** The one list of the app: a picture that failed in a list is known on the next screen too. */
internal val failedImages = FailedImages()

/**
 * The pictures whose last download failed, for as long as the app runs. A row that scrolls away forgets its state, so
 * [RemoteImage] asks here whether to start with its fallback, and when to try again. Only used on the main thread.
 */
internal class FailedImages(private val timeSource: TimeSource = TimeSource.Monotonic) {
    /** When each picture may be tried again. */
    private val retryAt = LinkedHashMap<String, TimeMark>()

    operator fun contains(url: String): Boolean = url in retryAt

    /**
     * [took] is how long the download ran before it failed. A slow failure held up the other pictures, so the next try
     * waits for [RETRY_PAUSE]. A quick one (no connection, no such file) costs nothing and is free to try again.
     */
    fun add(url: String, took: Duration) {
        retryAt[url] = timeSource.markNow() + if (took >= SLOW_FAILURE) RETRY_PAUSE else Duration.ZERO
        if (retryAt.size > LIMIT) retryAt.remove(retryAt.keys.first())
    }

    fun remove(url: String) {
        retryAt.remove(url)
    }

    /** How long to wait before [url] is tried again; zero for a picture that didn't fail. */
    fun pauseLeft(url: String): Duration = retryAt[url]?.let { -it.elapsedNow() }?.coerceAtLeast(Duration.ZERO) ?: Duration.ZERO

    fun clear() = retryAt.clear()

    companion object {
        /** Far more than a user scrolls past. The one that failed first goes first. */
        const val LIMIT: Int = 500
        val SLOW_FAILURE: Duration = 5.seconds
        val RETRY_PAUSE: Duration = 1.minutes
    }
}