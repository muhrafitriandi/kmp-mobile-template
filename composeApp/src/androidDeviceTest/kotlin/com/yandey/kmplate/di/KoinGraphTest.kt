package com.yandey.kmplate.di

import androidx.test.platform.app.InstrumentationRegistry
import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.core.security.SecureStore
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.startup.LaunchGate
import com.yandey.kmplate.testEnvironment
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock

/** The compiler plugin checks the graph at build time; this starts the real one on a device, the way the app does. */
class KoinGraphTest {
    @BeforeTest
    fun startKoin() = initKoin(testEnvironment) { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }

    /** Cancels the app scope first: it owns every DataStore, and the next test's graph opens the same files again. */
    @AfterTest
    fun tearDown() = runTest {
        GlobalContext.get().get<CoroutineScope>(named(KoinQualifiers.APP_SCOPE)).coroutineContext.job.cancelAndJoin()
        stopKoin()
    }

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
        koin.get<AppDirectories>()
        koin.get<KeyValueStoreFactory>()
        koin.get<ArticleRepository>() // sample:articles
        koin.get<SettingsRepository>() // sample:settings
        koin.get<ProfileRepository>() // sample:registration
    }

    // sample:start settings registration
    @Test
    fun eachStore_isItsOwnFile_soReadingOneNeverMeetsAnotherType() = runTest {
        // Koin ignores type arguments: two unnamed KeyValueStore<…> bindings replaced each other and the app crashed on launch.
        val koin = GlobalContext.get()

        koin.get<SettingsRepository>().observeSettings().first()
        koin.get<ProfileRepository>().observeProfile().first()
    }
    // sample:end

    // sample:start settings
    @Test
    fun theSettingsSample_isTheOneAppearanceSource() {
        GlobalContext.get().getAll<AppearanceSource>().size shouldBe 1
    }

    @Test
    fun theSettingsFile_isReadBeforeTheFirstFrame() {
        GlobalContext.get().getAll<Preload>().map { it.name } shouldContain "settings_app.json"
    }
    // sample:end

    @Test
    fun theLaunchGate_resolves() {
        GlobalContext.get().get<LaunchGate>()
    }

    @Test
    fun backgroundWork_resolves_andEveryPeriodicTaskHasAHandler() {
        val koin = GlobalContext.get()

        koin.get<BackgroundWork>()
        koin.get<BackgroundScheduler>() shouldBeSameInstanceAs koin.get<BackgroundScheduler>()
        // Building the runner fails when two handlers share a type.
        val handled = koin.get<TaskRunner>().definitions.map { it.type }.toSet()
        koin.getAll<PeriodicTask>().map { it.definition.type }.filterNot { it in handled } shouldBe emptyList()
    }

    @Test
    fun everyHeaderProvider_isCollected() {
        GlobalContext.get().getAll<HeaderProvider>().size shouldBe EXPECTED_HEADER_PROVIDERS
    }

    @Test
    fun singletons_areShared() {
        val koin = GlobalContext.get()

        koin.get<HttpClient>() shouldBeSameInstanceAs koin.get<HttpClient>()
        koin.get<SecureStore>() shouldBeSameInstanceAs koin.get<SecureStore>()
        koin.get<KeyValueStoreFactory>() shouldBeSameInstanceAs koin.get<KeyValueStoreFactory>()
    }

    private companion object {
        /** Accept-Language, X-Client-Id, X-Request-Id, X-Device-Info. */
        const val EXPECTED_HEADER_PROVIDERS = 4
    }
}