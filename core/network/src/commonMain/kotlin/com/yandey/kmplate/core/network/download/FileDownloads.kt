package com.yandey.kmplate.core.network.download

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.CachedFileError
import com.yandey.kmplate.core.common.file.CachedFiles
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.file.UNKNOWN_MIME_TYPE
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.common.storage.UserDataStore
import com.yandey.kmplate.core.network.MediaHttpClient
import com.yandey.kmplate.core.network.remoteCall
import com.yandey.kmplate.core.network.toNetworkError
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Downloads files into the app's cache (ADR 0043). A remote data source uses it:
 * `downloads.save("invoice.pdf", MAX_BYTES) { client.prepareGet(InvoiceResource.Pdf(id)) { fileDownload(onProgress) } }`,
 * with the API's `HttpClient`. A public file on another host goes through [savePublicFile].
 */
interface FileDownloads {
    /**
     * Sends [request] and writes the answer to a file in small pieces, never into memory as a whole. [name] is what the user
     * sees. Larger than [maxSizeBytes] is `PAYLOAD_TOO_LARGE`, and a device without room is `DISK_FULL`. Cancelling the
     * coroutine stops the download, and nothing of it stays. The file is deleted a day later: open or share it, or copy it.
     */
    suspend fun save(
        name: String,
        maxSizeBytes: Long,
        request: suspend () -> HttpStatement,
    ): Result<LocalFile, DataError>

    /**
     * [save] for a public file on any host, such as a picture a server named: the request goes through [MediaHttpClient], so
     * that host never gets the user's token. [onProgress] as in [fileDownload].
     */
    suspend fun savePublicFile(
        url: String,
        name: String,
        maxSizeBytes: Long,
        onProgress: (Float) -> Unit = {},
    ): Result<LocalFile, DataError>
}

@Single(binds = [FileDownloads::class, UserDataStore::class])
internal class FileDownloadsImpl(
    directories: AppDirectories,
    clock: Clock,
    private val media: Lazy<MediaHttpClient>,
    private val dispatchers: AppDispatchers,
) : FileDownloads,
    UserDataStore {
    private val files = CachedFiles(directories, FOLDER, clock)

    override val name = "downloads"

    override suspend fun clear(): EmptyResult<DataError.Local> = withContext(dispatchers.io) { files.deleteAll() }

    override suspend fun save(
        name: String,
        maxSizeBytes: Long,
        request: suspend () -> HttpStatement,
    ): Result<LocalFile, DataError> = withContext(dispatchers.io) {
        remoteCall { request().execute { it.saveAs(name, maxSizeBytes) } }.flatMap { it }
    }

    override suspend fun savePublicFile(
        url: String,
        name: String,
        maxSizeBytes: Long,
        onProgress: (Float) -> Unit,
    ): Result<LocalFile, DataError> = save(name, maxSizeBytes) { media.value.client.prepareGet(url) { fileDownload(onProgress) } }

    /** The API's client throws for a status that isn't a success, the media client doesn't. */
    private suspend fun HttpResponse.saveAs(name: String, maxSizeBytes: Long): Result<LocalFile, DataError> {
        if (!status.isSuccess()) return Result.Failure(status.value.toNetworkError())
        val body = bodyAsChannel()
        val type = contentType()?.withoutParameters()?.toString() ?: UNKNOWN_MIME_TYPE
        val bytes = ByteArray(PIECE_BYTES)
        return files.add(name, type, maxSizeBytes) { piece, maxBytes ->
            val read = body.readAvailable(bytes, 0, minOf(maxBytes, PIECE_BYTES.toLong()).toInt())
            if (read > 0) piece.write(bytes, 0, read)
            read.toLong()
        }.mapError {
            when (it) {
                CachedFileError.TooLarge -> DataError.Network.PAYLOAD_TOO_LARGE
                CachedFileError.Empty -> DataError.Network.UNKNOWN
                is CachedFileError.Storage -> it.error
            }
        }
    }

    private companion object {
        const val FOLDER = "downloads"
        const val PIECE_BYTES = 64 * 1024
    }
}