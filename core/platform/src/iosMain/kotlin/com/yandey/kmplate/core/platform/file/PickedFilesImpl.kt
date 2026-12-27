package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.file.UNKNOWN_MIME_TYPE
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Factory
import platform.UniformTypeIdentifiers.UTType

/** [PickedFiles] for the temporary copy that iOS makes for the app; it is deleted once kept. */
@Factory
internal class PickedFilesImpl(
    private val copies: PickedCopies,
    private val dispatchers: AppDispatchers,
) : PickedFiles {
    override suspend fun keep(picked: PickedFile, maxSizeBytes: Long): Result<LocalFile, PickedFileError> = withContext(dispatchers.io) {
        val file = Path(picked.uri)
        try {
            copies.add(SystemFileSystem.source(file), name = file.name, mimeType = mimeTypeOf(file.name), maxSizeBytes = maxSizeBytes)
        } catch (_: IOException) {
            Result.Failure(PickedFileError.Unreadable)
        } finally {
            SystemFileSystem.delete(file, mustExist = false)
        }
    }

    private fun mimeTypeOf(name: String): String =
        UTType.typeWithFilenameExtension(name.substringAfterLast('.', missingDelimiterValue = ""))?.preferredMIMEType ?: UNKNOWN_MIME_TYPE
}