package com.yandey.kmplate.di
import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.TaskRunner
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.locale.CurrentLanguage
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.common.startup.Preload
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.common.storage.UserData
import com.yandey.kmplate.core.common.storage.UserDataStore
import com.yandey.kmplate.core.common.sync.PendingWriteStore
import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.articles.ArticleDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskEventDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import com.yandey.kmplate.core.database.publishers.PublisherDao
import com.yandey.kmplate.core.database.sync.PendingWriteDao
import com.yandey.kmplate.core.database.sync.PendingWriteEntity
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.network.MediaHttpClient
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.header.ClientIdHeaderProvider
import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.DeviceInfoHeaderProvider
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.observability.Analytics
import com.yandey.kmplate.core.platform.file.PickedFiles
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.core.presentation.error.ErrorPresenter
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.security.SecureStore
import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.security.integrity.IntegrityConfig
import com.yandey.kmplate.core.webview.BundledPages
import com.yandey.kmplate.core.webview.WebSites
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import com.yandey.kmplate.feature.publishers.domain.repository.PublisherRepository
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import com.yandey.kmplate.feature.settings.domain.repository.SettingsRepository
import com.yandey.kmplate.integrity.IntegrityGate
import com.yandey.kmplate.startup.LaunchGate
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import org.koin.core.Koin
import org.koin.core.context.stopKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock

/**
 * The app's Koin graph as it runs. The compiler plugin checks at build time that every parameter has a binding; whether
 * a binding is registered at all, and whether a list holds every member (`List<PeriodicTask>`), shows only in a graph
 * that runs. Each platform's `KoinGraphTest` starts the real graph the way its app does and runs these. Every binding
 * function's type is resolved here (`KoinBindingsTest` fails when one is missing).
 */
abstract class KoinGraphContractTest {
    /** Starts the app's graph on this platform, with [config] on top, and returns it. */
    protected abstract fun startGraph(config: KoinAppDeclaration = {}): Koin

    /** Runs [test] while the main thread is free for the platform calls that need it. */
    protected abstract fun runWithMainThread(test: suspend () -> Unit)

    private lateinit var koin: Koin

    @BeforeTest
    fun start() {
        koin = startGraph()
    }

    @AfterTest
    fun tearDown() = runTest { stopGraph() }

    /** Cancels the app scope first: it owns every DataStore, and the next graph opens the same files again. */
    private suspend fun stopGraph() {
        koin.get<ApplicationScope>().coroutineContext.job.cancelAndJoin()
        stopKoin()
    }

    @Test
    fun images_haveAnEngineOfTheirOwn() {
        // The API's engine carries the debug inspector (Chucker), and a list of images would bury the API calls there.
        koin.get<HttpClient>().engine shouldBeSameInstanceAs koin.get<HttpClientEngine>()
        koin.get<MediaHttpClient>().client.engine shouldNotBeSameInstanceAs koin.get<HttpClientEngine>()
    }

    @Test
    fun everyBindingFunction_resolves() {
        koin.get<Clock>()
        koin.get<ApplicationScope>()
        koin.get<Logger>()
        koin.get<AppInfo>()
        koin.get<AppDirectories>()
        koin.get<NetworkConfig>()
        koin.get<IntegrityConfig>()
        koin.get<WebSites>()
        koin.get<DeviceInfo>()
        koin.get<ClientIdHeaderProvider>()
        koin.get<DeviceInfoHeaderProvider>()
        koin.get<HttpClientEngine>()
        koin.get<HttpClient>()
        koin.get<MediaHttpClient>()
        koin.get<TaskRunner>()
        koin.get<AppDatabase>()
        koin.get<ArticleDao>() // sample:articles
        koin.get<TaskEventDao>() // sample:backgroundtasks
        koin.get<TimerRunDao>() // sample:backgroundtasks
        koin.get<PublisherDao>() // sample:publishers
        koin.get<PendingWriteDao>()
        koin.get<PendingWriteStore>()
        koin.get<LanguageSetting>()
        koin.get<CurrentLanguage>().language.value shouldBe koin.get<LanguageSetting>().language.value
        koin.get<DeepLinkInbox>()
        koin.get<UserMessageController>()
        koin.get<SheetController>()
        koin.get<ErrorPresenter>()
        koin.getAll<PeriodicTask>()
    }

    @Test
    fun theFoundationBindings_resolve() {
        koin.get<AppDispatchers>()
        koin.get<CrashReporter>()
        koin.get<Analytics>()
        koin.get<SecureStore>()
        koin.get<DataCipher>()
        koin.get<DeviceIntegrity>()
        koin.get<ConnectivityObserver>()
        koin.get<TokenProvider>()
        koin.get<KeyValueStoreFactory>()
        koin.get<BackgroundWork>()
        koin.get<LaunchGate>()
        koin.get<IntegrityGate>()
        koin.get<ArticleRepository>() // sample:articles
        koin.get<SettingsRepository>() // sample:settings
        koin.get<ProfileRepository>() // sample:registration
        koin.get<PublisherRepository>() // sample:publishers
        koin.get<BundledPages>()
        koin.get<PickedFiles>()
    }

    // sample:start settings registration
    @Test
    fun eachStore_isItsOwnFile_soReadingOneNeverMeetsAnotherType() = runTest {
        // Koin ignores type arguments: two KeyValueStore<…> bindings replaced each other and the app crashed on launch.
        koin.get<SettingsRepository>().observeSettings().first()
        koin.get<ProfileRepository>().observeProfile().first()
    }
    // sample:end

    @Test
    fun everyDeclaredPeriodicTask_isCollected_andHasAHandler() {
        val periodic = koin.getAll<PeriodicTask>().map { it.definition.type }

        // A missing declaration (a package not scanned, two of one Koin key) leaves no error, only a shorter list: name each one.
        periodic.map { it.value } shouldContain "articles.refresh" // sample:articles
        periodic.map { it.value } shouldContain "demo.cleanup" // sample:backgroundtasks
        // Building the runner fails when two handlers share a type.
        koin.get<TaskRunner>().definitions.map { it.type }.toSet() shouldContainAll periodic
    }

    @Test
    fun everyHeaderProvider_isCollected() {
        koin.getAll<HeaderProvider>().size shouldBe EXPECTED_HEADER_PROVIDERS
    }

    // sample:start settings
    @Test
    fun theSettingsSample_isTheOneAppearanceSource() {
        koin.getAll<AppearanceSource>().size shouldBe 1
    }

    @Test
    fun theSettingsFile_isReadBeforeTheFirstFrame() {
        koin.getAll<Preload>().map { it.name } shouldContain "settings_app.json"
    }
    // sample:end

    @Test
    fun twoUnnamedPreloads_bothReachTheLaunchGate() = runTest {
        val awaited = MutableStateFlow(emptySet<String>())
        // From the start, like a feature's own: the app asks for the gate as soon as its graph runs.
        stopGraph()
        koin = startGraph {
            modules(
                module {
                    single { ThemePreload(awaited) } bind Preload::class
                    single { BiometricsPreload(awaited) } bind Preload::class
                },
            )
        }

        koin.get<LaunchGate>().isOpen.first { it }

        awaited.value shouldContainExactlyInAnyOrder setOf("theme", "biometrics")
        koin.getAll<Preload>().map { it.name } shouldContainAll listOf("theme", "biometrics", "settings_app.json") // sample:settings
    }

    @Test
    fun removingTheUsersData_leavesNoSecretPreferenceOrRow() = runWithMainThread {
        val secrets = koin.get<SecureStore>()
        val preferences = koin.get<KeyValueStoreFactory>().create("graph_test.json", TextSerializer)
        val rows = koin.get<PendingWriteDao>()
        secrets.put("token", "ada")
        preferences.update { "ada" }
        rows.insert(PendingWriteEntity(kind = "graph.test", payload = "ada", requestKey = "graph.test"))

        koin.get<UserData>().removeAll() shouldBe Result.Success(Unit)

        secrets.get("token") shouldBe Result.Success(null)
        preferences.current() shouldBe ""
        rows.pending("graph.test").shouldBeEmpty()
    }

    @Test
    fun everyPlaceThatKeepsUserData_isCollected() {
        koin.getAll<UserDataStore>().map { it.name } shouldContainAll
            listOf("secrets", "preferences", "database", "pictures", "picked files", "downloads", "language", "web pages")
    }

    @Test
    fun singletons_areShared() {
        koin.get<HttpClient>() shouldBeSameInstanceAs koin.get<HttpClient>()
        koin.get<SecureStore>() shouldBeSameInstanceAs koin.get<SecureStore>()
        koin.get<KeyValueStoreFactory>() shouldBeSameInstanceAs koin.get<KeyValueStoreFactory>()
        koin.get<BackgroundScheduler>() shouldBeSameInstanceAs koin.get<BackgroundScheduler>()
        koin.get<AppDatabase>() shouldBeSameInstanceAs koin.get<AppDatabase>()
    }

    private object TextSerializer : JsonDataStoreSerializer<String>("", String.serializer())

    /** A preload with no Koin name, like a preloaded store, that records when the gate awaits it. Each is a class of its own: Koin keys a binding by its type. */
    private abstract class RecordingPreload(
        override val name: String,
        private val awaited: MutableStateFlow<Set<String>>,
    ) : Preload {
        override suspend fun await() {
            // The gate awaits its preloads side by side.
            awaited.update { it + name }
        }
    }

    private class ThemePreload(awaited: MutableStateFlow<Set<String>>) : RecordingPreload("theme", awaited)

    private class BiometricsPreload(awaited: MutableStateFlow<Set<String>>) : RecordingPreload("biometrics", awaited)

    private companion object {
        /** Accept-Language, X-Client-Id, X-Request-Id, X-Device-Info. */
        const val EXPECTED_HEADER_PROVIDERS = 4
    }
}