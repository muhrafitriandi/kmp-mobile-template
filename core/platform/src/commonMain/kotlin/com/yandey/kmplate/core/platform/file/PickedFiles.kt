package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result

/**
 * What the user picked, as [rememberFilePicker] reports it: an address only the platform can read, and only for a while.
 * [PickedFiles.keep] turns it into a file of the app.
 *
 * @property uri A content address on Android, a path on iOS.
 */
data class PickedFile(val uri: String)

/** Copies what the user picked into the app (ADR 0038). Injected into ViewModels; tests use `FakePickedFiles` (`core:testing`). */
interface PickedFiles {
    /**
     * Copies [picked] into the app's cache, off the main thread. A file larger than [maxSizeBytes] isn't copied. Copies
     * older than a day are deleted on the way.
     */
    suspend fun keep(picked: PickedFile, maxSizeBytes: Long): Result<LocalFile, PickedFileError>
}

/** Why a picked file can't be used. */
sealed interface PickedFileError : Error {
    /** Larger than [maxSizeBytes], the limit it was checked against. */
    data class TooLarge(val maxSizeBytes: Long) : PickedFileError

    /** Gone, empty, or not readable (a file of a cloud drive while offline), or the device has no room for a copy. */
    data object Unreadable : PickedFileError
}