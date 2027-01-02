package com.yandey.kmplate.core.network

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.clearAuthTokens
import org.koin.core.annotation.Single

/** The tokens the HTTP client holds in memory. Without this, the next user's requests would still carry the last one's login. */
@Single
internal class LoginUserData(private val client: HttpClient) : UserDataStore {
    override val name = "login"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        client.clearAuthTokens()
        return Result.Success(Unit)
    }
}