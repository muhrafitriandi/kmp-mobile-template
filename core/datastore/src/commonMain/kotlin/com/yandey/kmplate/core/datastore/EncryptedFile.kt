package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataMigration
import androidx.datastore.core.okio.OkioSerializer
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.security.DataCipher
import okio.Buffer
import okio.BufferedSink
import okio.BufferedSource
import okio.ByteString.Companion.encodeUtf8
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.use

/**
 * The store file [name], encrypted on the device (ADR 0030): [HEADER], then what [cipher] returns for the content. The
 * header tells an encrypted file from one written before the store was encrypted, which is still read.
 */
internal class EncryptedFile(
    private val name: String,
    private val cipher: DataCipher,
) {
    /**
     * The file's plain content. An encrypted file whose key is lost can never be read again: a [CorruptionException], so the
     * store starts over. A key that can't be read right now is an [IOException]: the file stays as it is.
     */
    suspend fun read(source: BufferedSource): Buffer {
        if (!source.rangeEquals(0, HEADER)) return Buffer().apply { writeAll(source) }
        source.skip(HEADER.size.toLong())
        return when (val plain = cipher.decrypt(source.readByteArray(), context = name)) {
            is Result.Success -> Buffer().write(plain.data)
            is Result.Failure -> throw if (plain.error == DataError.Local.NOT_FOUND) CorruptionException("Cannot decrypt $name") else IOException("No key for $name now")
        }
    }

    suspend fun write(plain: Buffer, sink: BufferedSink) {
        when (val encrypted = cipher.encrypt(plain.readByteArray(), context = name)) {
            is Result.Success -> sink.write(HEADER).write(encrypted.data)
            is Result.Failure -> throw IOException("No key for $name now")
        }
    }

    /** Whether [path] holds a file from before the store was encrypted. */
    fun isPlain(path: Path): Boolean = systemFileSystem.exists(path) && systemFileSystem.read(path) { !rangeEquals(0, HEADER) }

    /** Encrypts the plain file at [path]. The old file is replaced in one step, so a crash leaves one of the two whole. */
    suspend fun encryptInPlace(path: Path) {
        val encrypted = Buffer()
        write(systemFileSystem.read(path) { Buffer().also { it.writeAll(this) } }, encrypted)
        val temporary = "$path.encrypting".toPath()
        systemFileSystem.write(temporary) { writeAll(encrypted) }
        systemFileSystem.atomicMove(temporary, path)
    }

    private companion object {
        /** No JSON file starts with it. The digit is the format's version. */
        val HEADER = "ENC1".encodeUtf8()
    }
}

/** [plain]'s format inside an [EncryptedFile]. */
internal class EncryptedSerializer<T>(
    private val plain: OkioSerializer<T>,
    private val file: EncryptedFile,
) : OkioSerializer<T> {
    override val defaultValue: T get() = plain.defaultValue

    override suspend fun readFrom(source: BufferedSource): T = plain.readFrom(file.read(source))

    override suspend fun writeTo(t: T, sink: BufferedSink) = file.write(Buffer().also { plain.writeTo(t, it) }, sink)
}

/**
 * Encrypts a file written before its store was encrypted, when the store is first opened: DataStore writes a file only
 * when its value changes, and a profile may never change again. Without a key right now it is left for the next start.
 */
internal class EncryptPlainFile<T>(
    private val file: EncryptedFile,
    private val path: Path,
) : DataMigration<T> {
    override suspend fun shouldMigrate(currentData: T): Boolean = file.isPlain(path)

    override suspend fun migrate(currentData: T): T {
        safeDataStoreCall { file.encryptInPlace(path) }
        return currentData
    }

    override suspend fun cleanUp() = Unit
}