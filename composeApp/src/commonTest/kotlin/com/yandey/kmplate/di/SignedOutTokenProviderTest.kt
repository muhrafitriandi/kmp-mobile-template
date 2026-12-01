package com.yandey.kmplate.di

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull

class SignedOutTokenProviderTest {
    @Test
    fun hasNoTokens_andNeverRefreshes() = runTest {
        val provider = SignedOutTokenProvider()

        assertNull(provider.current())
        assertNull(provider.refresh())
    }
}