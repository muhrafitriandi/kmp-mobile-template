package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.common.security.decryptText
import com.yandey.kmplate.core.common.security.encryptText

/**
 * One `TEXT` column with personal data, encrypted on the device (ADR 0030). The local data source encrypts what it gives
 * the DAO and decrypts what it reads, so the entity holds only what [encrypt] returned. Such a column can't be searched,
 * sorted or indexed.
 *
 * Rows written before the column was encrypted are still read, and are encrypted when they are next written.
 *
 * @param name `table.column`. Part of the encryption: never rename it after release.
 */
class EncryptedColumn(
    private val name: String,
    private val cipher: DataCipher,
) {
    /** What to store for [plain]. */
    suspend fun encrypt(plain: String): Result<String, DataError.Local> = cipher.encryptText(plain, context = name).map { PREFIX + it }

    /** The value of a [stored] cell. `Failure(NOT_FOUND)`: its key is gone, so it can never be read again. */
    suspend fun decrypt(stored: String): Result<String, DataError.Local> =
        if (stored.startsWith(PREFIX)) cipher.decryptText(stored.removePrefix(PREFIX), context = name) else Result.Success(stored)

    private companion object {
        /** Tells an encrypted cell from a plain one of an older version. The digit is the format's version. */
        const val PREFIX = "enc1:"
    }
}