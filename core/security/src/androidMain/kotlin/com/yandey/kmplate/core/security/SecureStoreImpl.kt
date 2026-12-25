package com.yandey.kmplate.core.security

import android.content.Context
import android.content.SharedPreferences
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import java.security.GeneralSecurityException

/**
 * Values are encrypted by [KeystoreCipher] (AES-256-GCM, key inside the Android Keystore) and stored in a private SharedPreferences
 * file; both are named [name]. `EncryptedSharedPreferences` is deprecated, so it isn't used. The file is opened by the
 * first call, on the IO dispatcher: Koin builds this class while the app starts.
 */
@Single
class SecureStoreImpl(
    @Provided context: Context,
    private val dispatchers: AppDispatchers,
    name: String = KeystoreConfig.SECURE_STORE,
) : SecureStore {
    private val preferences: SharedPreferences by lazy { context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE) }
    private val cipher = KeystoreCipher(keyAlias = name)
    private val mutex = Mutex()

    override suspend fun get(key: String): Result<String?, DataError.Local> = locked {
        val stored = preferences.getString(key, null) ?: return@locked Result.Success(null)
        try {
            Result.Success(cipher.decrypt(stored))
        } catch (e: GeneralSecurityException) {
            // Key invalidated (lock screen removed, restore onto another device) or data tampered: the values are lost for good.
            resetAfterKeyLoss(e)
        } catch (e: IllegalArgumentException) {
            resetAfterKeyLoss(e) // not valid Base64: written by something else
        }
    }

    override suspend fun put(key: String, value: String): EmptyResult<DataError.Local> = locked {
        committed(preferences.edit().putString(key, cipher.encrypt(value)))
    }

    override suspend fun remove(key: String): EmptyResult<DataError.Local> = locked { committed(preferences.edit().remove(key)) }

    override suspend fun clear(): EmptyResult<DataError.Local> = locked { committed(preferences.edit().clear()) }

    /** One operation at a time, off the main thread; any failure is reported and becomes a [DataError.Local], never a crash. */
    @Suppress("TooGenericExceptionCaught") // the error boundary of this store
    private suspend fun <T> locked(block: () -> Result<T, DataError.Local>): Result<T, DataError.Local> = withContext(dispatchers.io) {
        mutex.withLock {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UnexpectedFailures.report(e)
                Result.Failure(DataError.Local.UNKNOWN)
            }
        }
    }

    private fun committed(editor: SharedPreferences.Editor): EmptyResult<DataError.Local> = if (editor.commit()) Result.Success(Unit) else Result.Failure(DataError.Local.UNKNOWN)

    private fun resetAfterKeyLoss(cause: Exception): Result<String?, DataError.Local> {
        UnexpectedFailures.report(cause)
        preferences.edit().clear().commit()
        cipher.deleteKey()
        return Result.Failure(DataError.Local.NOT_FOUND)
    }
}