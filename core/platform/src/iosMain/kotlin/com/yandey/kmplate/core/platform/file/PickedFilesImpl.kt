package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.file.UNKNOWN_MIME_TYPE
import com.yandey.kmplate.core.common.result.Result
import kotlinx.cinterop.BetaInteropApi
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Factory
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping
import platform.UniformTypeIdentifiers.UTType

/** [PickedFiles] for the temporary copy that iOS makes for the app; it is deleted once kept. */
@Factory
internal class PickedFilesImpl(
    private val copies: PickedCopies,
    private val dispatchers: AppDispatchers,
) : PickedFiles {
    override suspend fun keep(picked: PickedFile, maxSizeBytes: Long): Result<LocalFile, PickedFileError> = withContext(dispatchers.io) {
        val file = Path(picked.uri)
        val name = file.name.composed()
        try {
            copies.add(SystemFileSystem.source(file), name = name, mimeType = mimeTypeOf(name), maxSizeBytes = maxSizeBytes)
        } catch (_: IOException) {
            Result.Failure(PickedFileError.Unreadable)
        } finally {
            SystemFileSystem.delete(file, mustExist = false)
        }
    }

    /** "á" as one character. iOS hands it over as two, a letter and its accent, which a server may show or compare wrongly. */
    @OptIn(BetaInteropApi::class)
    private fun String.composed(): String = NSString.create(string = this).precomposedStringWithCanonicalMapping

    private fun mimeTypeOf(name: String): String =
        UTType.typeWithFilenameExtension(name.substringAfterLast('.', missingDelimiterValue = ""))?.preferredMIMEType ?: UNKNOWN_MIME_TYPE
}