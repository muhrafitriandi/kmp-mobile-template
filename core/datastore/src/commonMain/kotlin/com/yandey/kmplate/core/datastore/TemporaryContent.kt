package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import okio.BufferedSink
import okio.BufferedSource
import okio.Path
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How long a temporary store keeps its value (ADR 0044): whichever limit comes first. Reading extends neither. */
internal class TemporaryLimits(
    private val expiresAfter: Duration,
    private val atMost: Duration,
) {
    init {
        require(expiresAfter.isPositive() && atMost >= expiresAfter) { "expiresAfter is positive and at most atMost: $expiresAfter, $atMost" }
    }

    fun timesOf(firstSavedAt: Instant, changedAt: Instant) = SavedTimes(firstSavedAt, changedAt, expiresAt = minOf(changedAt + expiresAfter, firstSavedAt + atMost))
}

/** When a value was first saved and last changed, and the moment from which it no longer counts. */
internal data class SavedTimes(
    val firstSavedAt: Instant,
    val changedAt: Instant,
    val expiresAt: Instant,
) {
    /** Also when [now] is well before the last change: the phone's clock was set back, so nobody knows how old the value is. */
    fun isOver(now: Instant): Boolean = now >= expiresAt || now < changedAt - CLOCK_CORRECTION

    fun writeTo(sink: BufferedSink) {
        val times = listOf(firstSavedAt, changedAt, expiresAt).joinToString(" ") { it.toEpochMilliseconds().toString() }
        sink.writeUtf8("$HEADER $times\n")
    }

    companion object {
        /** The digit is the format's version. */
        private const val HEADER = "TMP1"
        private const val MAX_LINE_BYTES = 80L
        private const val PARTS = 4

        /** The network corrects a clock by seconds, which says nothing about the value. */
        private val CLOCK_CORRECTION = 5.minutes

        /** Reads the first line of a temporary file, or null when it isn't one. */
        fun readFrom(source: BufferedSource): SavedTimes? {
            val end = source.indexOf('\n'.code.toByte(), fromIndex = 0, toIndex = MAX_LINE_BYTES)
            val parts = if (end >= 0) source.readUtf8LineStrict().split(' ') else emptyList()
            val times = parts.drop(1).mapNotNull { it.toLongOrNull() }.map(Instant::fromEpochMilliseconds)
            val isWhole = parts.size == PARTS && times.size == PARTS - 1 && parts.first() == HEADER
            return if (isWhole) SavedTimes(times[0], times[1], times[2]) else null
        }

        /** Whether the temporary file at [path] can go: it is over, empty, or no whole file. Its value isn't read. */
        fun isOver(path: Path, clock: Clock): Boolean = systemFileSystem.read(path) { readFrom(this) }?.isOver(clock.now()) ?: true
    }
}

/** What a temporary file holds. Without [times] nothing is stored, and [value] is the store's default. */
internal data class TemporaryContent<T>(
    val value: T,
    val times: SavedTimes?,
)

/**
 * A line with the times, then what [value] writes. The times stay readable in an encrypted file and in one that no store
 * opens anymore, so both can be deleted. Nothing stored is an empty file.
 */
internal class TemporarySerializer<T>(private val value: OkioSerializer<T>) : OkioSerializer<TemporaryContent<T>> {
    override val defaultValue = TemporaryContent(value.defaultValue, times = null)

    override suspend fun readFrom(source: BufferedSource): TemporaryContent<T> {
        if (source.exhausted()) return defaultValue
        val times = SavedTimes.readFrom(source) ?: throw CorruptionException("Cannot read the times of a temporary file")
        return TemporaryContent(value.readFrom(source), times)
    }

    override suspend fun writeTo(t: TemporaryContent<T>, sink: BufferedSink) {
        val times = t.times ?: return
        times.writeTo(sink)
        value.writeTo(t.value, sink)
    }
}