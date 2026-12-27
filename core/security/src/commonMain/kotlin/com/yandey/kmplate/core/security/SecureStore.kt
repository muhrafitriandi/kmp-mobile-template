package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result

/**
 * Encrypted key-value storage for secrets (tokens): Android Keystore on Android, Keychain on iOS. Never put secrets in
 * DataStore, Room, logs or build config. Values survive app restarts but not a reinstall or a restore onto another device.
 */
interface SecureStore {
    /** The stored value, or `Success(null)` when there is none. `Failure(NOT_FOUND)` means stored values were lost (key invalidated). */
    suspend fun get(key: String): Result<String?, DataError.Local>

    /** Stores [value] under [key], replacing any value already there. */
    suspend fun put(key: String, value: String): EmptyResult<DataError.Local>

    /** Removes the value under [key]; removing a missing key succeeds. */
    suspend fun remove(key: String): EmptyResult<DataError.Local>

    /** Removes every value of this app. Signing out calls `UserData.removeAll()`, which includes this. */
    suspend fun clear(): EmptyResult<DataError.Local>
}