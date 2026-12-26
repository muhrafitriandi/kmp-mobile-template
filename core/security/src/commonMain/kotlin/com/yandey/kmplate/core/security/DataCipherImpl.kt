package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.onSuccess
import com.yandey.kmplate.core.common.result.recover
import com.yandey.kmplate.core.common.security.DataCipher
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.io.encoding.Base64

/**
 * AES-256-GCM with a random nonce per call and the context as associated data. The key is random, made on first use, and
 * kept in [DataKeyStore]; in memory it stays for the life of the process, so the Keystore or Keychain is asked once.
 * Nothing is loaded before the first call, which runs off the main thread: Koin builds this class while the app starts.
 */
@Single(binds = [DataCipher::class])
internal class DataCipherImpl(
    private val keys: DataKeyStore,
    private val dispatchers: AppDispatchers,
) : DataCipher {
    private val aes by lazy { cryptographyProvider.get(AES.GCM) }
    private val mutex = Mutex()
    private var loadedKey: AES.GCM.Key? = null

    override suspend fun encrypt(plain: ByteArray, context: String): Result<ByteArray, DataError.Local> = withContext(dispatchers.default) {
        key().map { it.cipher().encrypt(plain, context.encodeToByteArray()) }
    }

    override suspend fun decrypt(encrypted: ByteArray, context: String): Result<ByteArray, DataError.Local> = withContext(dispatchers.default) {
        key().flatMap { it.open(encrypted, context) }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // every provider throws its own type for "not authentic"
    private suspend fun AES.GCM.Key.open(encrypted: ByteArray, context: String): Result<ByteArray, DataError.Local> = try {
        Result.Success(cipher().decrypt(encrypted, context.encodeToByteArray()))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The caller decides what a loss means, and reports it.
        Result.Failure(DataError.Local.NOT_FOUND)
    }

    private suspend fun key(): Result<AES.GCM.Key, DataError.Local> = mutex.withLock {
        loadedKey?.let { Result.Success(it) } ?: storedOrNewKey().onSuccess { loadedKey = it }
    }

    // Only a key that is really gone is replaced. When it can't be read right now, a new one would make all data unreadable.
    private suspend fun storedOrNewKey(): Result<AES.GCM.Key, DataError.Local> = keys.get(KEY_NAME)
        .recover { error -> if (error == DataError.Local.NOT_FOUND) Result.Success(null) else Result.Failure(error) }
        .flatMap { stored -> if (stored != null) Result.Success(decodeKey(stored)) else newKey() }

    private suspend fun decodeKey(stored: String): AES.GCM.Key = aes.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, Base64.decode(stored))

    private suspend fun newKey(): Result<AES.GCM.Key, DataError.Local> {
        val key = aes.keyGenerator(AES.Key.Size.B256).generateKey()
        return keys.put(KEY_NAME, Base64.encode(key.encodeToByteArray(AES.Key.Format.RAW))).map { key }
    }

    private companion object {
        const val KEY_NAME = "data_key_v1"
    }
}

/** The platform's own cryptography: the JDK providers on Android, CryptoKit on iOS. Named, so nothing is looked up by reflection. */
internal expect val cryptographyProvider: CryptographyProvider