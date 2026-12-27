package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSource
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The folder of copied files, `<cache>/picked/<time>_<random>`: the name says when a copy can go. The file's own name is
 * only in [LocalFile.name], so a path never has a character that an address (`RemoteImage`) reads as something else.
 */
@Factory
internal class PickedCopies(
    directories: AppDirectories,
    private val clock: Clock,
) {
    private val files: FileSystem = SystemFileSystem
    private val root = Path(directories.cache, FOLDER)

    /** Copies [source] in small pieces, so a large file never fills the memory. Whatever stops it leaves nothing behind. */
    suspend fun add(
        source: RawSource,
        name: String,
        mimeType: String,
        maxSizeBytes: Long,
    ): Result<LocalFile, PickedFileError> {
        deleteOld()
        val copy = Path(root, "${clock.now().toEpochMilliseconds()}_${Uuid.random().toHexString()}")
        var size = 0L
        try {
            files.createDirectories(root)
            size = source.use { from -> files.sink(copy).buffered().use { to -> from.copyTo(to, limit = maxSizeBytes) } }
        } catch (_: IOException) {
            // No room left, or the app that owns the file stopped sending: the user picks again.
            size = 0L
        } finally {
            if (size !in 1..maxSizeBytes) files.delete(copy, mustExist = false)
        }
        return when {
            size == 0L -> Result.Failure(PickedFileError.Unreadable)
            size > maxSizeBytes -> Result.Failure(PickedFileError.TooLarge(maxSizeBytes))
            else -> Result.Success(LocalFile(copy.toString(), shownName(name), mimeType, size))
        }
    }

    /** Every copy, however new. */
    fun deleteAll(): EmptyResult<DataError.Local> = try {
        if (files.exists(root)) files.list(root).forEach { files.delete(it, mustExist = false) }
        Result.Success(Unit)
    } catch (_: IOException) {
        Result.Failure(DataError.Local.UNKNOWN)
    }

    private fun deleteOld() {
        if (!files.exists(root)) return
        files.list(root).filter { it.createdAt() < clock.now() - KEPT }.forEach { files.delete(it, mustExist = false) }
    }

    private fun Path.createdAt(): Instant = Instant.fromEpochMilliseconds(name.substringBefore('_').toLongOrNull() ?: 0)

    private companion object {
        const val FOLDER = "picked"
        val KEPT = 1.days
    }
}

/** Another app chose this name: only its last part, without line breaks, and never empty. */
internal fun shownName(name: String): String =
    name.substringAfterLast('/').substringAfterLast('\\').filterNot { it.isISOControl() }.trim().takeLast(MAX_NAME_LENGTH).ifEmpty { "file" }

private const val MAX_NAME_LENGTH = 100

/** Copies until this source ends, [limit] is passed or the caller is cancelled; returns how much was copied. */
private suspend fun RawSource.copyTo(sink: Sink, limit: Long): Long {
    val chunk = Buffer()
    var copied = 0L
    while (copied <= limit) {
        currentCoroutineContext().ensureActive()
        val read = readAtMostTo(chunk, CHUNK_BYTES)
        if (read < 0) break
        sink.write(chunk, read)
        copied += read
    }
    return copied
}

private const val CHUNK_BYTES = 64L * 1024

/** The type of a file nobody can name. */
internal const val UNKNOWN_TYPE = "application/octet-stream"