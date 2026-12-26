package com.yandey.kmplate.core.testing.platform

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.file.PickedFile
import com.yandey.kmplate.core.platform.file.PickedFileError
import com.yandey.kmplate.core.platform.file.PickedFiles

/** [PickedFiles] without a file: hands out [next], after checking its size like the real one. */
class FakePickedFiles(
    /** What the next picked file turns into. */
    var next: Result<LocalFile, PickedFileError> = Result.Success(photo()),
) : PickedFiles {
    /** The files asked for so far, oldest first. */
    val kept = mutableListOf<PickedFile>()

    override suspend fun keep(picked: PickedFile, maxSizeBytes: Long): Result<LocalFile, PickedFileError> {
        kept += picked
        val file = (next as? Result.Success)?.data
        return if (file != null && file.sizeBytes > maxSizeBytes) Result.Failure(PickedFileError.TooLarge(maxSizeBytes)) else next
    }

    companion object {
        /** A picked photo; nothing is at its path. */
        fun photo(sizeBytes: Long = 2_000_000): LocalFile = LocalFile(path = "/cache/picked/1/ada.jpg", name = "ada.jpg", mimeType = "image/jpeg", sizeBytes = sizeBytes)
    }
}