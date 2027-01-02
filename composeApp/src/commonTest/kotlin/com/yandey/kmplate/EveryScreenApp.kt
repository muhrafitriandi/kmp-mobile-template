package com.yandey.kmplate

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.buildDatabase
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import com.yandey.kmplate.core.network.createMediaHttpClient
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.database.inMemoryDatabaseBuilder
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeEntries
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
import com.yandey.kmplate.core.webview.BundledPages
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module

/** The app with every real screen, started on the fake home so that each of them can be opened and left. */
@Composable
internal fun EveryScreenApp(onNavigator: (Navigator) -> Unit) = AppShell(startRoute = FakeRoute.Home, deepLinkParsers = emptyList(), routeSerializers = fakeRouteSerializers) {
    onNavigator(it)
    fakeEntries(navigator = it)
    appEntries(it)
}

/**
 * For [startAppTestKoin]: every feature runs on its real repositories, over an empty database, a server that is down and a
 * scheduler that runs nothing. So a new feature needs no fake of its own here.
 */
internal fun offlineDataModule(): Module = module {
    single<AppDatabase> { inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(get()) }
    single<HttpClientEngine> { MockEngine { respondError(HttpStatusCode.NotFound) } }
    single { createMediaHttpClient(engine = get(), config = get(), logger = get()) }
    single<ConnectivityObserver> { Online }
    single<BackgroundScheduler> { FakeBackgroundScheduler() }
    // Never arrives, so no web view is drawn: Compose's test scene on iOS can't hold one (ADR 0035).
    single<BundledPages> { BundledPages { awaitCancellation() } }
}

private object Online : ConnectivityObserver {
    override val status = MutableStateFlow(ConnectivityStatus.AVAILABLE)
}