package com.yandey.kmplate.core.platform.file

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.file.UNKNOWN_MIME_TYPE
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.withContext
import kotlinx.io.asSource
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import java.io.IOException

/** [PickedFiles] through the `ContentResolver`, which asks the app that owns the file. */
@Factory
internal class PickedFilesImpl(
    @Provided context: Context,
    private val copies: PickedCopies,
    private val dispatchers: AppDispatchers,
) : PickedFiles {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun keep(picked: PickedFile, maxSizeBytes: Long): Result<LocalFile, PickedFileError> = withContext(dispatchers.io) {
        val uri = Uri.parse(picked.uri)
        try {
            val stream = resolver.openInputStream(uri) ?: return@withContext Result.Failure(PickedFileError.Unreadable)
            copies.add(stream.asSource(), name = nameOf(uri), mimeType = resolver.getType(uri) ?: UNKNOWN_MIME_TYPE, maxSizeBytes = maxSizeBytes)
        } catch (_: IOException) {
            Result.Failure(PickedFileError.Unreadable)
        } catch (_: SecurityException) {
            // The permission to read it ended with the process it was given to.
            Result.Failure(PickedFileError.Unreadable)
        }
    }

    private fun nameOf(uri: Uri): String = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        .orEmpty()
}