package com.yandey.kmplate.core.testing.network

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.download.FileDownloads
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.readRawBytes
import io.ktor.http.contentType

/**
 * Writes nothing. [save] sends its request, so a test server sees it; [savePublicFile] records the address in [publicUrls]
 * and reports it half done. [failure] makes every download fail.
 */
class FakeFileDownloads : FileDownloads {
    var failure: DataError? = null
    val publicUrls = mutableListOf<String>()

    override suspend fun save(
        name: String,
        maxSizeBytes: Long,
        request: suspend () -> HttpStatement,
    ): Result<LocalFile, DataError> {
        val response = request().execute()
        return result(name, response.contentType()?.toString().orEmpty(), response.readRawBytes().size.toLong())
    }

    override suspend fun savePublicFile(
        url: String,
        name: String,
        maxSizeBytes: Long,
        onProgress: (Float) -> Unit,
    ): Result<LocalFile, DataError> {
        publicUrls += url
        onProgress(HALF)
        return result(name, mimeType = "image/jpeg", sizeBytes = 1)
    }

    private fun result(
        name: String,
        mimeType: String,
        sizeBytes: Long,
    ): Result<LocalFile, DataError> = failure?.let { Result.Failure(it) } ?: Result.Success(LocalFile("/downloads/$name", name, mimeType, sizeBytes))

    private companion object {
        const val HALF = 0.5f
    }
}