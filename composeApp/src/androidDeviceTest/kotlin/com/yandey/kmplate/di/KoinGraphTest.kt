package com.yandey.kmplate.di

import androidx.test.platform.app.InstrumentationRegistry
import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.security.SecureStore
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Clock

/** The compiler plugin checks the graph at build time; this starts the real one on a device, the way the app does. */
class KoinGraphTest {
    @BeforeTest
    fun startKoin() = initKoin { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun everyFoundationBinding_resolves() {
        val koin = GlobalContext.get()

        koin.get<AppDispatchers>()
        koin.get<Clock>()
        koin.get<CoroutineScope>(named(KoinQualifiers.APP_SCOPE))
        koin.get<Logger>()
        koin.get<CrashReporter>()
        koin.get<Analytics>()
        koin.get<SecureStore>()
        koin.get<ConnectivityObserver>()
        koin.get<TokenProvider>()
        koin.get<HttpClient>()
    }

    @Test
    fun everyHeaderProvider_isCollected() {
        assertEquals(EXPECTED_HEADER_PROVIDERS, GlobalContext.get().getAll<HeaderProvider>().size)
    }

    @Test
    fun singletons_areShared() {
        val koin = GlobalContext.get()

        assertSame(koin.get<HttpClient>(), koin.get<HttpClient>())
        assertSame(koin.get<SecureStore>(), koin.get<SecureStore>())
    }

    private companion object {
        /** Accept-Language, X-Client-Id, X-Request-Id, X-Device-Info. */
        const val EXPECTED_HEADER_PROVIDERS = 4
    }
}