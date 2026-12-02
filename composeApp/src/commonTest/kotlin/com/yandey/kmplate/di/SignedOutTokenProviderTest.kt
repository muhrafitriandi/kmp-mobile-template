package com.yandey.kmplate.di

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SignedOutTokenProviderTest {
    @Test
    fun hasNoTokens_andNeverRefreshes() = runTest {
        val provider = SignedOutTokenProvider()

        provider.current() shouldBe null
        provider.refresh() shouldBe null
    }
}