package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.file.CachedFileError
import com.yandey.kmplate.core.common.file.CachedFiles
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.io.IOException
import kotlinx.io.RawSource
import org.koin.core.annotation.Factory
import kotlin.time.Clock

/** The copies of what the user picked, in a folder of the cache. */
@Factory
internal class PickedCopies(
    directories: AppDirectories,
    clock: Clock,
) {
    private val copies = CachedFiles(directories, FOLDER, clock)

    /** Copies [source] and closes it. */
    suspend fun add(
        source: RawSource,
        name: String,
        mimeType: String,
        maxSizeBytes: Long,
    ): Result<LocalFile, PickedFileError> = try {
        source.use { from -> copies.add(name, mimeType, maxSizeBytes, readPiece = from::readAtMostTo) }.mapError {
            when (it) {
                CachedFileError.TooLarge -> PickedFileError.TooLarge(maxSizeBytes)

                // No room left, or nothing in it: the user picks again.
                CachedFileError.Empty, is CachedFileError.Storage -> PickedFileError.Unreadable
            }
        }
    } catch (_: IOException) {
        // The app that owns the file stopped sending.
        Result.Failure(PickedFileError.Unreadable)
    }

    fun deleteAll(): EmptyResult<DataError.Local> = copies.deleteAll()

    private companion object {
        const val FOLDER = "picked"
    }
}