package com.yandey.kmplate.core.common.security

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import kotlin.io.encoding.Base64

/**
 * Encrypts data the app keeps on the device: a settings file, a column with personal data (ADR 0030). One key, made on
 * first use and kept in the Android Keystore's or the iOS Keychain's protection, never leaves the device. Bound by
 * `core:security`. Secrets themselves (tokens) go to `SecureStore`, not here.
 *
 * `context` says where the data belongs (a file name, `table.column`). It isn't secret and isn't stored: decrypting with
 * another context fails, so encrypted data can't be moved to another place unnoticed.
 */
interface DataCipher {
    /** Encrypts [plain]; the same input gives a different output each time. */
    suspend fun encrypt(plain: ByteArray, context: String): Result<ByteArray, DataError.Local>

    /**
     * Decrypts what [encrypt] returned. `Failure(NOT_FOUND)` means the data is lost for good: its key is gone, or it was
     * changed. Any other failure is about now (an iPhone not unlocked since its restart): keep the data and try later.
     */
    suspend fun decrypt(encrypted: ByteArray, context: String): Result<ByteArray, DataError.Local>
}

/** [DataCipher.encrypt] for a text column: Base64 of the encrypted bytes. */
suspend fun DataCipher.encryptText(plain: String, context: String): Result<String, DataError.Local> = encrypt(plain.encodeToByteArray(), context).map(Base64::encode)

/** Reads what [encryptText] returned. Text that isn't Base64 was never encrypted by it and is `NOT_FOUND`. */
suspend fun DataCipher.decryptText(encrypted: String, context: String): Result<String, DataError.Local> {
    val bytes = try {
        Base64.decode(encrypted)
    } catch (_: IllegalArgumentException) {
        return Result.Failure(DataError.Local.NOT_FOUND)
    }
    return decrypt(bytes, context).map { it.decodeToString() }
}