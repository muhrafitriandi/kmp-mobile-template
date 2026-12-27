package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** Tokens and other secrets. The key in [DataKeyStore] stays: it says nothing about the user, and what it encrypted is removed. */
@Single
internal class SecretsUserData(private val secrets: SecureStore) : UserDataStore {
    override val name = "secrets"

    override suspend fun clear(): EmptyResult<DataError.Local> = secrets.clear()
}