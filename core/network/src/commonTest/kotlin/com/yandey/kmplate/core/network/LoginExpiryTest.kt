package com.yandey.kmplate.core.network

import app.cash.turbine.test
import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.network.TestServer
import com.yandey.kmplate.core.testing.network.testNetworkConfig
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test

class LoginExpiryTest {
    private val loginExpiry = LoginExpiry()
    private val server = TestServer({ respondError(HttpStatusCode.Unauthorized) })

    private fun TestScope.client(tokens: TokenProvider) = createHttpClient(server.engine(this), testNetworkConfig(), emptyList(), tokens, Logger, loginExpiry = loginExpiry)

    @Test
    fun aLoginThatCannotBeRenewed_isReportedOnce_forAllRequests_evenWhenNobodyListensYet() = runTest {
        val client = client(Tokens { null })

        List(3) { async { safeApiCall<Unit> { client.get("item/$it") } } }.awaitAll()
        // The next request is sent without a login.
        safeApiCall<Unit> { client.get("later") } shouldBe Result.Failure(DataError.Network.UNAUTHORIZED)

        loginExpiry.expired.test {
            awaitItem()
            expectNoEvents()
        }
    }

    @Test
    fun aRenewalThatDoesNotReachTheServer_endsNoLogin() = runTest {
        val client = client(Tokens { throw IOException("offline") })

        safeApiCall<Unit> { client.get("a") } shouldBe Result.Failure(DataError.Network.UNKNOWN)

        loginExpiry.expired.test { expectNoEvents() }
    }

    @Test
    fun aRenewedLogin_thatMayNotDoThis_isNotExpired() = runTest {
        val client = client(Tokens { BearerTokens("new", "refresh") })

        safeApiCall<Unit> { client.get("a") } shouldBe Result.Failure(DataError.Network.UNAUTHORIZED)

        loginExpiry.expired.test { expectNoEvents() }
    }

    @Test
    fun aUserWhoIsNotLoggedIn_hasNoLoginToExpire() = runTest {
        val client = client(Tokens(stored = null) { null })

        safeApiCall<Unit> { client.get("a") } shouldBe Result.Failure(DataError.Network.UNAUTHORIZED)

        loginExpiry.expired.test { expectNoEvents() }
    }

    @Test
    fun removingTheUsersData_makesTheNextRequestUseTheNextUsersLogin() = runTest {
        val tokens = Tokens(stored = BearerTokens("ada", "refresh")) { null }
        val open = TestServer({ respondOk() })
        val client = createHttpClient(open.engine(this), testNetworkConfig(), emptyList(), tokens, Logger)
        safeApiCall<Unit> { client.get("a") }

        LoginUserData(client).clear() shouldBe Result.Success(Unit)
        tokens.stored = BearerTokens("grace", "refresh")
        safeApiCall<Unit> { client.get("a") }

        open.requests.map { it.headers[HttpHeaders.Authorization] } shouldBe listOf("Bearer ada", "Bearer grace")
    }

    /** Forgets its tokens when the server has no new ones, as [TokenProvider.refresh] asks. */
    private class Tokens(
        var stored: BearerTokens? = BearerTokens("old", "refresh"),
        private val renew: () -> BearerTokens?,
    ) : TokenProvider {
        override suspend fun current() = stored

        override suspend fun refresh(): BearerTokens? = renew().also { stored = it }
    }
}