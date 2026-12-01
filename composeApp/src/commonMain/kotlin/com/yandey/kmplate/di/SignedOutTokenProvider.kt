package com.yandey.kmplate.di

import com.yandey.kmplate.core.network.TokenProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import org.koin.core.annotation.Single

/**
 * The template has no authentication yet: requests go out without `Authorization`. An auth feature replaces this binding with
 * its own `TokenProvider` (tokens in `SecureStore`, single-flight refresh) and deletes this class.
 */
@Single(binds = [TokenProvider::class])
class SignedOutTokenProvider : TokenProvider {
    override suspend fun current(): BearerTokens? = null

    override suspend fun refresh(): BearerTokens? = null
}