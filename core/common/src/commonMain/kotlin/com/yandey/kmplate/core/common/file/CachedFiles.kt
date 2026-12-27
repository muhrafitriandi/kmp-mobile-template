package com.yandey.kmplate.core.common.file

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.reportedLocalError
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * A folder of files that can be picked or downloaded again, `<cache>/<folder>/<time>_<random>`: the time says when one can
 * go. The file's own name is only in [LocalFile.name], so a path never has a character that an address (`RemoteImage`) reads
 * as something else, and a server or another app never decides where a file is written. One module owns a folder and removes
 * it with the user's data (ADR 0042). Call it off the main thread.
 */
class CachedFiles(
    directories: AppDirectories,
    folder: String,
    private val clock: Clock,
) {
    private val files: FileSystem = SystemFileSystem
    private val root = Path(directories.cache, folder)

    /**
     * Writes what [readPiece] delivers until it returns -1. It gets a buffer to fill and how many bytes to add at most, so a
     * large file never fills the memory. Whatever stops it leaves nothing behind: cancellation, the limit, an exception of
     * [readPiece], which is rethrown. Files older than a day are deleted on the way.
     */
    suspend fun add(
        name: String,
        mimeType: String,
        maxSizeBytes: Long,
        readPiece: suspend (into: Buffer, maxBytes: Long) -> Long,
    ): Result<LocalFile, CachedFileError> {
        val file = Path(root, "${clock.now().toEpochMilliseconds()}_${Uuid.random().toHexString()}")
        var size = 0L
        var isComplete = false
        return try {
            size = storing { create(file) }.use { it.copy(maxSizeBytes, readPiece) }
            isComplete = size in 1..maxSizeBytes
            when {
                isComplete -> Result.Success(LocalFile(file.toString(), shownName(name), mimeType, size))
                size == 0L -> Result.Failure(CachedFileError.Empty)
                else -> Result.Failure(CachedFileError.TooLarge)
            }
        } catch (e: StorageException) {
            Result.Failure(CachedFileError.Storage(e.error))
        } finally {
            if (!isComplete) files.delete(file, mustExist = false)
        }
    }

    /** Deletes every file, however new. */
    fun deleteAll(): EmptyResult<DataError.Local> = try {
        all().forEach { files.delete(it, mustExist = false) }
        Result.Success(Unit)
    } catch (e: IOException) {
        Result.Failure(reportedLocalError(e))
    }

    private fun create(file: Path): Sink {
        all().filter { it.createdAt() < clock.now() - KEPT }.forEach { files.delete(it, mustExist = false) }
        files.createDirectories(root)
        return files.sink(file).buffered()
    }

    private suspend fun Sink.copy(limit: Long, readPiece: suspend (Buffer, Long) -> Long): Long {
        val piece = Buffer()
        var copied = 0L
        while (copied <= limit) {
            currentCoroutineContext().ensureActive()
            val read = readPiece(piece, PIECE_BYTES)
            if (read < 0) break
            storing { write(piece, read) }
            copied += read
        }
        storing { flush() }
        return copied
    }

    private fun all(): Collection<Path> = if (files.exists(root)) files.list(root) else emptyList()

    private fun Path.createdAt(): Instant = Instant.fromEpochMilliseconds(name.substringBefore('_').toLongOrNull() ?: 0)

    /** Tells a full disk from an [IOException] of whoever delivers the file. */
    private inline fun <T> storing(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw StorageException(reportedLocalError(e))
    }

    private class StorageException(val error: DataError.Local) : Exception()

    private companion object {
        const val PIECE_BYTES = 64L * 1024
        val KEPT = 1.days
    }
}

/** Why a file was not kept. */
sealed interface CachedFileError : Error {
    /** It has nothing in it. */
    data object Empty : CachedFileError

    /** It is larger than the caller allows. */
    data object TooLarge : CachedFileError

    /** The device couldn't store it, for the reason in [error]: mostly, it is full. */
    data class Storage(val error: DataError.Local) : CachedFileError
}

/** The type of a file nobody can name. */
const val UNKNOWN_MIME_TYPE: String = "application/octet-stream"

/** Somebody else chose this name: only its last part, without line breaks, and never empty. */
private fun shownName(name: String): String =
    name.substringAfterLast('/').substringAfterLast('\\').filterNot { it.isISOControl() }.trim().takeLast(MAX_NAME_LENGTH).ifEmpty { "file" }

private const val MAX_NAME_LENGTH = 100