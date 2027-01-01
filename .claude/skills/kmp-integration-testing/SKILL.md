---
name: kmp-integration-testing
description: |
  Integration testing for this KMP (Android + iOS) project - real production classes wired together, with test doubles only at the boundaries that leave the device: TestServer + testHttpClient (MockEngine under the real createHttpClient) for HTTP, inMemoryDatabaseBuilder / fileDatabaseBuilder + buildDatabase for Room, a temp file for DataStore, TestClock for time, all from core:testing. Covers the *IntegrationTest naming rule, which tests run on the host JVM, an Android device and the iOS simulator (no Robolectric), the android.device.test plugin, Room migration tests, contract tests for platform implementations, and the failure modes worth testing. Use it when writing or reviewing tests that touch a database, network, file system, DataStore, Keychain/Keystore or the clock. Trigger on "integration test", "IntegrationTest", "in-memory Room", "migration test", "MockEngine", "TestServer", "test offline-first", "test the DAO", "test DataStore", "contract test", or "test with a real database".
---

# KMP Integration Testing

> For in-memory tests with fakes, see **kmp-unit-testing**; for Compose UI on a device, **kmp-ui-testing**; for the client and envelope under test, **kmp-network**; for repositories, DAOs and stores, **kmp-data-layer**; for errors, **kmp-error-handling**; for the test source sets and plugins, **kmp-build-logic** [Test source sets](../kmp-build-logic/SKILL.md#test-source-sets).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Testing]** | General integration-testing practice: true in any codebase |
| **[KMP]** | What changes because the tests must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (the host test filter, the convention plugins, `checkModuleDependencies`) |

How to read its examples:
- **`(live code)`** marks `core:testing` and the tests of `core:*` modules (`ArticleDaoIntegrationTest`, `AppDatabaseMigrationIntegrationTest`, `SafeApiCallTest`, `JsonDataStoreIntegrationTest`, `SecureStoreContractTest`), which every project keeps (the `articles` DAO test goes with the reference feature).
- **`articles`** examples come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature.
- The repository + Room + MockEngine example is written against the real `articles` classes and was **verified on an Android emulator**, but it is not checked in. Names like `AuthRemoteDataSourceImpl` are **illustrative**.

Versions in use when this skill was last checked: Ktor 3.6.2, Room 3.0.3 (`androidx.room3`), kotlinx-coroutines 1.11.0, Kotest 6.2.7, Turbine 1.2.1, DataStore 1.3.0. Your project's `gradle/libs.versions.toml` is authoritative.

---

## Principles

- **[Testing] Real inside the device, fake only at its boundary:** HTTP through `TestServer`, Room in memory or in a temp file, time through `TestClock` ([What "boundary" means](#what-boundary-means-the-rule)).
- **[Project] Production wiring under test:** `testHttpClient` builds the real `createHttpClient`, `buildDatabase` the real database ([Tools](#tools)).
- **[Project] Written once in `commonTest`,** run on the host, an Android device and the iOS simulator; no Robolectric ([Where integration tests live and run](#where-integration-tests-live-and-run), [No Robolectric](#no-robolectric)).
- **[KMP] One contract test per `expect`/`actual` interface,** subclassed per platform ([Contract tests](#contract-tests-for-platform-implementations)).

---

## What is an integration test (sharp definition)

An integration test:

- Crosses **at least one** I/O / process / external-state boundary.
- Wires **real** production classes together inside the device: real repositories, real DAOs, real data sources, the real `HttpClient` setup, real mappers, real domain logic.
- Swaps test doubles **only at the boundaries that leave the device**: `MockEngine` for HTTP, an in-memory (or temp-file) Room database for storage (a real SQLite engine, acceptable as the persistence boundary), a temp file for DataStore, `TestClock` for time.

Examples:

- ✅ `ArticleRepositoryImpl` + real `ArticleRemoteDataSourceImpl` (on `testHttpClient`) + real `ArticleLocalDataSourceImpl` + in-memory `AppDatabase` → integration.
- ✅ `ArticleDao` + in-memory `AppDatabase` → integration (a real SQLite engine, even though the data lives in RAM). Live: `ArticleDaoIntegrationTest`.
- ✅ A migration test on `AppDatabase` → integration. Live: `AppDatabaseMigrationIntegrationTest`.
- ✅ `ArticleRemoteDataSourceImpl` on the production client with `TestServer` → integration (the HTTP boundary). Live: `ArticleRemoteDataSourceImplTest`, `SafeApiCallTest`, `HttpClientFactoryTest`.
- ✅ `SecureStoreImpl` on the real Keystore / Keychain → integration. Live: `SecureStoreTest` (per platform).
- ✅ `SignInViewModel` + real `SignInUseCase` + real `AuthRepositoryImpl` + real `AuthRemoteDataSourceImpl` + `TestServer` → integration (illustrative: the network boundary is crossed, even though the test starts at the ViewModel).
- ❌ `ArticleRepositoryImpl` + `FakeArticleRemoteDataSource` + `FakeArticleLocalDataSource` → unit (no I/O boundary crossed). Live: `ArticleRepositoryImplTest` (**kmp-unit-testing**).

### When to switch to a different skill

- The test runs entirely in memory with no I/O → **kmp-unit-testing**.
- The test exercises Compose UI on a device or simulator → **kmp-ui-testing**.

---

## Tools

**[Project]** Everything comes from `core:testing` (test-only, `kmp-module-structure`), which exports its libraries with `api`, so a module's tests need one line:

```kotlin
// <module>/build.gradle.kts
commonTest.dependencies {
    implementation(projects.core.testing)
    implementation(projects.feature.<name>.testing)   // the feature's fakes and builders, if needed
}
```

| Concern | Library / helper (live code) |
|---|---|
| Test framework | `kotlin.test` (`@Test`, `@BeforeTest`, `@AfterTest`; never JUnit annotations in shared tests), added by `kmp.library` |
| Assertions | Kotest assertions (`shouldBe`, `shouldBeNull`, `shouldBeEmpty`, …); never AssertK |
| Coroutines | `kotlinx-coroutines-test` (`runTest`, `TestScope`, `StandardTestDispatcher`, `UnconfinedTestDispatcher`) |
| Flows | Turbine (`flow.test { awaitItem() }`) |
| Network boundary | `TestServer`, `testHttpClient(server, this)`, `respondJson(...)`, `TEST_BASE_URL`, `NoTokens`, `RecordingLogWriter` (`core.testing.network`; Ktor `ktor-client-mock` underneath) |
| Storage boundary | `inMemoryDatabaseBuilder<T>()`, `testDatabasePath(name)`, `fileDatabaseBuilder<T>(path)` (`core.testing.database`), finished with `buildDatabase(...)` from `core:database` |
| Dispatchers | `TestAppDispatchers(dispatcher)` (`core.testing.coroutines`) |
| Time | `TestClock` (`core.testing.time`; starts at 2026-01-01, moves only with `advanceBy` / `now = …`) |
| Runners | Android host JVM (`testAndroidHostTest`), Android device (`connectedAndroidDeviceTest`), iOS simulator (`iosSimulatorArm64Test`) |

---

## What "boundary" means: the rule

**[Testing]** Inside the device, **everything is real**. At the device boundary, **everything is faked**.

| Boundary | Replacement |
|---|---|
| Network (HTTP) | `TestServer` + `testHttpClient(server, this)`: Ktor `MockEngine` under the **production** `createHttpClient` (same plugins, envelope handling, headers and retries; no tokens; base URL `TEST_BASE_URL`) |
| Storage (Room) | `inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(...)`: an in-memory Room database built per platform, finished like production (bundled driver, query dispatcher) |
| Storage that must be reopened (migrations) | `testDatabasePath(name)` + `fileDatabaseBuilder<AppDatabase>(path)` |
| DataStore / files | a uniquely named file under okio's `FileSystem.SYSTEM_TEMPORARY_DIRECTORY`, deleted in `@AfterTest` (okio comes with `core:datastore`) |
| Keychain / Keystore | the real platform store on the device / simulator, cleared before and after each test |
| Time | `TestClock`, injected wherever production takes a `kotlin.time.Clock` (**[Project]** production never reads `Clock.System`; Konsist `CodingRulesTest`) |

**[Project] The Keychain on the iOS simulator.** Kotlin/Native's default test run starts a *standalone* simulator, which has no Keychain (`errSecNotAvailable`, -25291). Two settings fix it:
- With `-Pios.simulator.device=<name or UDID>`, the tests run on that already booted device instead (`KotlinMultiplatform.kt`; `ios.yml` boots one).
- A booted device then needs the `keychain-access-groups` entitlement (`errSecMissingEntitlement`, -34018). A module whose iOS tests use the Keychain ships `src/iosTest/entitlements.plist` (live: `core:security`), and the convention plugin links it into the simulator test binary (`-sectcreate __TEXT __entitlements`, `IosTesting.TEST_ENTITLEMENTS`).

Locally: `xcrun simctl boot "iPhone 16"`, then `./gradlew iosSimulatorArm64Test -Pios.simulator.device="iPhone 16"`.

If you find yourself faking a *repository* or *data source* in an integration test, the test is actually a unit test: move it.

**[KMP]** Background work (WorkManager, `BGTaskScheduler`) has no shared test harness: they are platform APIs. Test the common logic a worker delegates to here; test the platform wiring in a platform-only device test.

---

## How to enumerate the test cases for an integration

Same discipline as unit tests, framed for collaboration:

> **"How could this collaboration break?"**

Default checklist:

- Malformed network response (missing field, wrong type, partial JSON, HTML instead of JSON).
- HTTP error status (4xx, 5xx) and how the cache reacts (it must stay).
- An error envelope vs. a non-envelope error body (`kmp-network` [Envelope](../kmp-network/SKILL.md#envelope-baseresponset)).
- Network timeout / I/O failure / cancellation (cancellation must be rethrown, never turned into an error).
- Retries: idempotent requests retried on 5xx and I/O, never 4xx, never POST/PATCH.
- Concurrent writer + reader on the same DAO or store.
- Partial DB write (several tables in one `@Transaction`: does the rollback work?).
- Transient failure → retry succeeds.
- Cache vs. source of truth: stale local row, fresh remote row, which wins? A refresh replaces; a page append updates a moved item in place.
- Time-driven behavior (cache lifetime, token expiry, a clock that goes backwards) with `TestClock`.
- Schema migration paths (every `AppDatabase` version bump gets a migration test).
- Unknown enum values, unknown fields, null fields in DTOs.
- Unicode and emoji round-tripping through storage (`"👩‍🚀 Launch"`).

Stop when you cannot name another collaboration failure mode without changing the contract.

---

## DAO + in-memory Room

The in-memory builder is the only platform-specific part (Android needs a `Context`, iOS does not), and it already lives in `core:testing` as `expect inline fun <reified T : RoomDatabase> inMemoryDatabaseBuilder()`. **[Project]** Finish it exactly like production, with `buildDatabase(dispatchers)` from `core:database` (bundled driver + query dispatcher), passing test dispatchers:

```kotlin
// core/database — commonTest/.../articles/ArticleDaoIntegrationTest.kt (live code)
@OptIn(ExperimentalCoroutinesApi::class)
class ArticleDaoIntegrationTest {
    private fun withDatabase(block: suspend TestScope.(AppDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun withDao(block: suspend TestScope.(ArticleDao) -> Unit) = withDatabase { block(it.articleDao()) }

    @Test
    fun replaceAll_dropsTheOldCache_andStoresThePageState() = withDao { dao ->
        dao.replaceAll(listOf(article(1, position = 0), article(2, position = 1)), state(nextOffset = 2))

        dao.replaceAll(listOf(article(3, position = 0)), state(nextOffset = 1, refreshedAt = 9))

        dao.observeAll().first().map { it.id } shouldBe listOf(3L)
        dao.pageState() shouldBe state(nextOffset = 1, refreshedAt = 9)
    }

    @Test
    fun observers_seeEveryWrite() = withDao { dao ->
        dao.observeById(1).test {
            awaitItem().shouldBeNull()
            dao.replaceAll(listOf(article(1, position = 0, title = "👩‍🚀 Launch")), state(nextOffset = 1))
            awaitItem()?.title shouldBe "👩‍🚀 Launch"
        }
    }
}
```

- **[Project]** Always `close()` the database, in `finally` (or `@AfterTest`). In-memory does not mean leak-free.
- **[KMP]** `allowMainThreadQueries()` does not exist with the bundled driver and is not needed: every DAO function is `suspend` or returns a `Flow`.
- A `withX { }` helper that builds, runs and closes per test keeps each test independent; a fresh database per test, never one shared across tests.
- Entity builders (`article(id, position)`) live next to the tests that need them; a feature's domain builders live in `feature:<name>:testing`.
- A test-only `@Database` in `commonTest` works too: the `room` plugin runs KSP on the test compilations (`kspAndroidDeviceTest`, `kspIosSimulatorArm64Test`, …). The `room` plugin is applied only in `core:database`.

### Migration tests

**[Project]** Migration tests need a database that is written by the old schema and then reopened, so they use a file: `testDatabasePath(fileName)` (deletes any old file, and on iOS its `-wal`/`-shm`/`-journal` side files) and `fileDatabaseBuilder<AppDatabase>(path)`. Write the old version with the bundled driver, then open the current `AppDatabase` and assert the rows survived:

```kotlin
// core/database — commonTest/.../AppDatabaseMigrationIntegrationTest.kt (live code)
@Test
fun version1To2_keepsTheArticles_andAddsAnEmptyPageState() = runTest {
    val path = testDatabasePath("migration_1_2.db")
    BundledSQLiteDriver().open(path).run {
        createExportedSchema<AppDatabase>(version = 1)
        execSQL(
            "INSERT INTO articles (id, title, summary, image_url, site_name, url, published_at_millis, position) " +
                "VALUES (7, 'Starship', 'Flight 12', NULL, 'NASA', 'https://example.com/7', 1700000000000, 0)",
        )
        close()
    }

    val db = fileDatabaseBuilder<AppDatabase>(path).buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
    try {
        db.articleDao().observeAll().first().map { it.id to it.title } shouldBe listOf(7L to "Starship")
        db.articleDao().pageState().shouldBeNull()
    } finally {
        db.close()
    }
}
```

- **[Project]** The old version comes from the schema Room exported, never from hand-copied SQL: `createExportedSchema<AppDatabase>(version = n)` (`core:database` `commonTest`) runs that version's tables, indices, views and Room's setup, then sets `user_version`. The `room` convention plugin writes every committed `schemas/<database>/<version>.json` into the generated `exportedSchemas` (`generateExportedSchemas`, in the build directory), so the device and the simulator have it without reading files.
- Each database has its own versions, schema folder and migration tests: `createExportedSchema<CacheDatabase>(version = n)` builds another database's old version the same way, and the test opens it with that database's builder.
- One test per version bump: `scripts/new-table.sh` writes it for a new table (`<Model>MigrationIntegrationTest`, also with `--database`); for another change, copy one with `version = <old>`. Room exports the new version's JSON when the database compiles; commit it, because the next bump's test builds from it.
- `room3-testing`'s `MigrationTestHelper` isn't used: its constructors differ per platform and need the schema files at runtime.

---

## Remote data source + TestServer

**[Project]** `TestServer(vararg responses)` records every request and answers in order (the last response repeats). `testHttpClient(server, this)` builds the **production** `createHttpClient` on top of it: no tokens (`NoTokens`), `TEST_BASE_URL`, logs to a `RecordingLogWriter`, and retry back-off on the test's virtual time (`server.engine(scope)` uses `StandardTestDispatcher(testScheduler)`), so retries don't slow the test down. `respondJson(body, status)` sends a JSON response; `respond(...)` / `respondError(status)` come from Ktor. Optional parameters: `headerProviders`, `tokens`, `logWriter`, `logLevel`, `baseUrl` (to test a base URL with its own path).

```kotlin
// feature/articles/data — commonTest/.../remote/ArticleRemoteDataSourceImplTest.kt (live code, abridged)
private val downloads = FakeFileDownloads()

private fun TestScope.source(server: TestServer) = ArticleRemoteDataSourceImpl(testHttpClient(server, this), downloads)

@Test
fun aPage_isRequestedWithLimitAndOffset_andParsed() = runTest {
    val server = TestServer({ respondJson(PAGE) })
    val source = source(server)

    val page = source.fetchPage(offset = 40, limit = 20)

    server.requests.single().url.toString() shouldBe "${TEST_BASE_URL}v4/articles/?limit=20&offset=40"
    page.shouldBeInstanceOf<Result.Success<*>>()
    val data = (page as Result.Success).data
    data.next shouldBe "https://api.test.local/v4/articles/?limit=20&offset=60"
    data.results.single().title shouldBe "Starship"
}

@Test
fun aServerError_becomesANetworkError() = runTest {
    val source = source(TestServer({ respondJson("{}", HttpStatusCode.InternalServerError) }))

    source.fetchPage(0, 20) shouldBe Result.Failure(DataError.Network.SERVER_ERROR)
}

@Test
fun aBodyThatIsNotThePage_becomesASerializationError() = runTest {
    val source = source(TestServer({ respondJson("<html>maintenance</html>") }))

    source.fetchPage(0, 20) shouldBe Result.Failure(DataError.Network.SERIALIZATION)
}
```

- `server.requests` holds every request (URL, method, headers, body). Assert on it: it's free coverage of paths, query parameters and headers.
- Use the API's **real** response shape, including fields the app ignores and `null`s, so the DTOs' `ignoreUnknownKeys` and nullability are tested too.
- These tests need no `Context`, so they run on the host JVM; their class names end in `Test`, not `IntegrationTest` ([Where integration tests live and run](#where-integration-tests-live-and-run)).

**Error shapes.** Every remote data source on an enveloped API gets the two error shapes the backend can send (`kmp-network` [Envelope](../kmp-network/SKILL.md#envelope-baseresponset)). `safeApiCall` turns an error envelope into `DataError.Api(code, message, fieldErrors, correlationId)`; a non-envelope error body falls back to the HTTP status:

```kotlin
// Illustrative data source; the same mapping is tested live in core/network SafeApiCallTest
@Test
fun anErrorEnvelope_becomesAnApiError_withCodeFieldErrorsAndCorrelationId() = runTest {
    val server = TestServer({
        respondJson(
            """{"success":false,"correlationId":"c-1","errors":{"code":"VALIDATION_ERROR","details":[{"message":"Taken","type":"username"}]}}""",
            HttpStatusCode.UnprocessableEntity,
        )
    })
    val remote = AuthRemoteDataSourceImpl(testHttpClient(server, this))

    val expected = DataError.Api(code = "VALIDATION_ERROR", message = "Taken", fieldErrors = listOf(DataError.Api.FieldError("username", "Taken")), correlationId = "c-1")
    remote.signIn(aSignInRequest()) shouldBe Result.Failure(expected)
}

@Test
fun aNonEnvelopeErrorBody_fallsBackToTheHttpStatus() = runTest {
    val server = TestServer({ respond("<html>Bad gateway</html>", HttpStatusCode.BadGateway) })
    val remote = AuthRemoteDataSourceImpl(testHttpClient(server, this))

    remote.signIn(aSignInRequest()) shouldBe Result.Failure(DataError.Network.SERVER_ERROR)
}
```

With several `details`, `message` joins their messages with a newline and `fieldErrors` keeps one entry per detail that names an input (live: `SafeApiCallTest.errorEnvelopeOn4xx_keepsCodeMessagesEveryFieldErrorAndCorrelationId` and `detailsWithoutAType_areNoFieldError_andBlankMessagesAreDropped`).

An API without the envelope (like the Spaceflight News API behind `articles`) uses `safeRawApiCall`; then only the HTTP status matters (live: `aNotFound_withANonEnvelopeBody_keepsItsStatus`).

**Retries** are part of the client: idempotent methods are retried on 5xx and I/O failures, up to the limit; 4xx, POST and PATCH never are. Pass several responses to see a retry succeed (`TestServer({ respondError(BadGateway) }, { respondJson(...) })`), and assert on `server.requests.size` that a failing POST is sent exactly once (live: `HttpClientFactoryTest.post_isNeverRetried`).

---

### Asserting URLs

**[Project]** Every resource (**kmp-network** [Resources](../kmp-network/SKILL.md#resources)) has a URL test. `href(resource)` from `core:testing` returns the path and query the client appends to the base URL, built with the client's own `ResourcesFormat`, so the test needs no `HttpClient`, no server and no coroutine:

```kotlin
// feature/articles/data — commonTest/.../remote/resource/ArticlesTest.kt (live code)
@Test
fun aPage_keepsThePathTheTrailingSlashAndTheQueryOrder() {
    href(Articles(limit = 20, offset = 0)) shouldBe "v4/articles/?limit=20&offset=0"
}
```

- **[Project]** Pin the whole string: path, trailing slash, query order and encoding. A URL change is then a visible test change.
- **[Project]** The data source test still checks one full request URL through `TestServer` (`server.requests.single().url`): that proves the resource is the one the data source sends, under the base URL.
- **[Ktor]** Ktor's own `href` starts with `/`; the helper drops it so the result reads like the `@Resource` path. The client keeps the base URL's path either way (`ResourcesTest` in `core:network`).

## Multi-layer: repository + Room + TestServer

Wire the full data layer to test offline-first behavior end-to-end. Only `MockEngine` and the in-memory Room are stand-ins:

```kotlin
// feature/<name>/data — commonTest/.../repository/ArticleRepositoryIntegrationTest.kt
// (verified on an Android emulator with the articles classes; needs the android.device.test plugin, see below)
@OptIn(ExperimentalCoroutinesApi::class)
class ArticleRepositoryIntegrationTest {
    private fun withRepository(server: TestServer, block: suspend TestScope.(ArticleRepositoryImpl, AppDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
        try {
            val repository = ArticleRepositoryImpl(
                remote = ArticleRemoteDataSourceImpl(testHttpClient(server, this), FakeFileDownloads()),
                local = ArticleLocalDataSourceImpl(db.articleDao()),
                clock = TestClock(),
            )
            block(repository, db)
        } finally {
            db.close()
        }
    }

    @Test
    fun cachedArticles_areServedFirst_thenReplacedByTheRefresh() = withRepository(TestServer({ respondJson(PAGE) })) { repository, db ->
        db.articleDao().replaceAll(listOf(cached(id = 1, title = "Local")), ArticlePageStateEntity(nextOffset = 1, refreshedAtMillis = 0))

        repository.observeArticles().test {
            awaitItem().single().title shouldBe "Local"
            repository.refresh() shouldBe Result.Success(Unit)
            awaitItem().single().title shouldBe "Starship"
        }
    }

    @Test
    fun aFailedRefresh_keepsTheCache() = withRepository(TestServer({ respondJson("{}", HttpStatusCode.InternalServerError) })) { repository, db ->
        db.articleDao().replaceAll(listOf(cached(id = 1, title = "Local")), ArticlePageStateEntity(nextOffset = 1, refreshedAtMillis = 0))

        repository.refresh() shouldBe Result.Failure(ArticlesError.Data(DataError.Network.SERVER_ERROR))
        repository.observeArticles().first().single().title shouldBe "Local"
    }
}
```

- Data-layer classes are `internal`; the test lives in the same module's `commonTest`, so it sees them.
- The feature's `data` module already depends on `core:database` and `core:network`; its tests get the helpers from `core:testing`.

---

## Contract tests for platform implementations

**[KMP]** When one interface has an `actual` implementation per platform (`SecureStore`: Keystore on Android, Keychain on iOS), write the behavior once as an `abstract` contract test in `commonTest` and subclass it in each platform test source set:

```kotlin
// core/security — commonTest/.../SecureStoreContractTest.kt (live code, abridged: KDoc and most tests left out)
abstract class SecureStoreContractTest {
    protected abstract fun createStore(): SecureStore

    protected lateinit var store: SecureStore

    @BeforeTest
    fun setUp() = runTest {
        store = createStore()
        store.clear()
    }

    @AfterTest
    fun tearDown() = runTest { store.clear() }

    @Test
    fun aMissingKey_isNull_notAnError() = runTest {
        store.get("missing") shouldBe Result.Success(null)
    }
    // …
}

// androidDeviceTest/.../SecureStoreTest.kt (live code, abridged): the real Android Keystore
class SecureStoreTest : SecureStoreContractTest() {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val dispatchers = object : AppDispatchers {
        override val main = Dispatchers.Main
        override val io = Dispatchers.IO
        override val default = Dispatchers.Default
    }

    override fun createStore(): SecureStore = SecureStoreImpl(context, dispatchers)
    // …
}

// iosTest/.../SecureStoreTest.kt (live code, abridged): the real Keychain, same contract
class SecureStoreTest : SecureStoreContractTest() {
    override fun createStore(): SecureStore = SecureStoreImpl(service = TEST_SERVICE)
    // …
}
```

The Android test uses the real dispatchers because the Keystore is real I/O. Platform test source sets may use platform APIs (`InstrumentationRegistry`, Foundation); `commonTest` never does.

**[Project]** Every `expect`/`actual` pair with behavior has a test on both platforms. When there is no interface to subclass, a `commonTest` class named `*ContractIntegrationTest` (device and simulator only) calls the `expect` directly. When the platforms must differ, there is one small test per platform source set.

| `expect` / `actual` | Test | Runs on |
| --- | --- | --- |
| `SecureStore` (Keystore, Keychain) | `SecureStoreContractTest` → `SecureStoreTest` | device, simulator |
| `ConnectivityObserver` (`ConnectivityManager`, `nw_path_monitor`) | `ConnectivityObserverContractTest` → `ConnectivityObserverTest` (the device must be online) | device, simulator |
| `createPlatformEngine` + `platformNetworkError` (OkHttp, Darwin) | `PlatformEngineContractIntegrationTest`: an unresolvable host and a refused connection are both `NO_INTERNET`, with no request leaving the device | device, simulator |
| `currentLanguageTag`, `currentDeviceInfo` | `PlatformInfoContractIntegrationTest`: a BCP 47 tag, complete device info | device, simulator |
| `systemFileSystem` | `JsonDataStoreIntegrationTest` | device, simulator |
| `dynamicColorScheme` | `DynamicColorSchemeUiTest` per platform: wallpaper schemes from Android 12, null on iOS | device, simulator |
| `installUncaughtExceptionHook` | `UncaughtExceptionReporterTest` (Android, host JVM), `UncaughtExceptionHookTest` (iOS): report first, then the previous hook | host, simulator |
| `currentLocaleTag`, `stylePattern`, `timePattern`, `formatPattern`, `platformDecimal`, `platformNumber` (`java.time`, `NSDateFormatter`) | `LocaleFormatTest`: the same strings for `en` and `id` on both | host, simulator |
| `skeletonPattern`, `relativeText`, `rangeText` (`android.icu`, Foundation) | `DatePatternsContractIntegrationTest`: the same strings on both, 20 locales | device, simulator |
| `platformNetworkError` mapping table | `PlatformNetworkErrorTest` per platform | host, simulator |

A new `expect` with behavior gets a row here and a test in the same PR.

---

## DataStore + a temp file

```kotlin
// core/datastore — commonTest/.../JsonDataStoreIntegrationTest.kt (live code)
class JsonDataStoreIntegrationTest {
    private val file: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "datastore_test_${Random.nextLong()}${DataStoreFiles.EXTENSION}"

    @AfterTest
    fun deleteFile() = FileSystem.SYSTEM.delete(file, mustExist = false)

    @Test
    fun aCorruptFile_resetsToDefaults_andIsReported() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("{ corrupt") }
        val dispatchers = TestAppDispatchers(StandardTestDispatcher(testScheduler))

        val reported = unexpectedFailuresDuring {
            createDataStore(TestSettingsSerializer, dispatchers) { file.toString() }.data.first() shouldBe TestSettings()
        }

        // Reported once, and without what the file held.
        reported.single().stackTraceToString() shouldNotContain "{ corrupt"
    }
}
```

- A unique file name per test instance, deleted afterwards.
- **[Project]** A feature's store class is tested on the real `DataStoreKeyValueStoreFactory` and a fresh temp directory, the way Koin builds it, with `backgroundScope` as the app scope:

```kotlin
// feature/settings/data — commonTest/.../SettingsRepositoryIntegrationTest.kt (live code, abridged)
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "settings_test_${Random.nextLong()}"

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun TestScope.repository() = SettingsRepositoryImpl(
        AppSettingsStore(
            DataStoreKeyValueStoreFactory(
                AppDirectories(files = directory.toString(), cache = directory.toString()),
                TestAppDispatchers(StandardTestDispatcher(testScheduler)),
                ApplicationScope(backgroundScope),
                FakeDataCipher(),
            ),
        ),
    )
```

- **[Project]** Only one `DataStore` may be active per file in a process: to check what was persisted, read the file itself (or close the first store's scope), never open a second store on the same file.

---

## Where integration tests live and run

**[Project]** Integration tests are written once in **`commonTest`** and run on both platforms:

| Test touches | Class name | Android | iOS |
|---|---|---|---|
| Only `TestServer` and/or `TestClock` | `*Test` | Host JVM: `testAndroidHostTest` (CI and `check` run it) | `iosSimulatorArm64Test` |
| Room, DataStore files, Keystore, anything needing a `Context` or the device | `*IntegrationTest` | **Device**: `connectedAndroidDeviceTest` | `iosSimulatorArm64Test` |

Room on the Android target needs a real `Context`, so Room-touching tests cannot run on the Android host JVM (that would require Robolectric). Two conventions keep them out of the host run:

1. **Name the class `*IntegrationTest`.** The `kmp.library` convention plugin excludes `*IntegrationTest` and `*UiTest` from the host test tasks (`HOST_EXCLUDED_TEST_PATTERNS`, `kmp-build-logic`):
   ```kotlin
   tasks.withType<Test>().configureEach {
       filter {
           HOST_EXCLUDED_TEST_PATTERNS.forEach(::excludeTestsMatching)   // "*UiTest", "*IntegrationTest"
           isFailOnNoMatchingTests = false
       }
   }
   ```
   `Test` tasks are only the JVM host tests: device tests and iOS tests are unaffected. On the host JVM, `inMemoryDatabaseBuilder()` would fail (no instrumentation), which is why this rule matters.
2. **Apply `android.device.test`** (`alias(libs.plugins.convention.android.device.test)`) to the module, so its `commonTest` also runs as `connectedAndroidDeviceTest`. `core:database`, `core:datastore` and `core:security` apply it; `compose.ui.test` (and so `cmp.feature`) applies it too. **A feature `data` module does not by default**: add the plugin when you add its first `*IntegrationTest`, or that test runs only on iOS.

Run one class on a device: `./gradlew :<module>:connectedAndroidDeviceTest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=.*ArticleDaoIntegrationTest.*"` (Gradle's `--tests` doesn't work on device tests).

**[Project]** CI (`.github/workflows/ci.yml`) and the pre-push `./gradlew check` run only the host tests. The `iOS` workflow (`.github/workflows/ios.yml`: nightly, by hand, PRs labelled `ios`) runs the iOS simulator tests (jobs that get no Mac from GitHub start again every 3 hours, and until then a PR shows a neutral check that says what isn't tested yet, [ADR 0041](../../../docs/adr/0041-ios-checks-without-a-mac.md)), and the `Android device` workflow (`.github/workflows/android-device.yml`: an emulator, nightly, by hand, PRs labelled `android-device`; nightly and by hand on `minSdk`, Android 14 and `targetSdk`) runs `connectedAndroidDeviceTest`. On a PR, both test only the modules the change can break, its module and every dependent (**kmp-build-logic**, "Affected modules"). An integration test is done when it is green on the iOS simulator **and** on an Android device/emulator. Kover counts host tests only, so `*IntegrationTest` classes don't add coverage; keep the logic they exercise covered by unit tests too.

Test names have no spaces or backticks (`replaceAll_dropsTheOldCache_andStoresThePageState`): they run as Android device tests, and this project names all tests `thing_doesSomething_whenCondition`.

---

## No Robolectric

**[Project]** Robolectric is not in the stack. If you reach for it, the test is either:

- A unit test (move it to `kmp-unit-testing` and replace Android dependencies with fakes), or
- An integration test that must run on a real device/emulator (Android) and the simulator (iOS).

Robolectric simulates the framework just well enough to mislead: failures don't reproduce on device, and passing tests can mask real-device bugs.

---

## Mutation testing here is opt-in

`kotlin-mutation-testing` works on integration tests too, but the per-test cost is high (Room boots, the client starts). Don't apply it by default.

Reach for it when:

- An integration suite covers a high-value flow (auth, payments, sync correctness).
- You suspect specific tests are passing without exercising the contract.

Run on demand, only when asked.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Test that needs a device (Room, DataStore, Keystore) | `<Class>IntegrationTest`: kept off the host by `HOST_EXCLUDED_TEST_PATTERNS` | `ArticleDaoIntegrationTest` |
| Host-safe boundary test (`TestServer`) | `<Class>Test` | `ArticleRemoteDataSourceImplTest`, `SafeApiCallTest` |
| Platform contract | abstract `<Interface>ContractTest` in `commonTest`, `<Interface>Test` per platform | `SecureStoreContractTest`, `SecureStoreTest` |
| Old schema in a migration test | `createExportedSchema<Database>(version = n)` | `createExportedSchema<AppDatabase>(version = 1)` |
| Migration test | `version<From>To<To>_<what survives>` | `version1To2_keepsTheArticles_andAddsAnEmptyPageState` |

---

## Anti-patterns

| Anti-pattern | What to do instead |
|---|---|
| Real network hitting a real server | `TestServer` + `testHttpClient`. |
| A hand-built `HttpClient(MockEngine) { install(ContentNegotiation) }` | `testHttpClient(server, this)`: the production client, so envelope handling, headers and retries are tested too. |
| A hand-built Room builder (`setDriver(...)`, `setQueryCoroutineContext(...)`) | `inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(TestAppDispatchers(...))`, finished like production. |
| A new `expect fun testDatabaseBuilder()` per module | The one in `core:testing`. |
| `MockWebServer`, `AndroidJUnit4`, `ApplicationProvider`, `InstrumentationRegistry` or `java.*` in `commonTest` | JVM/Android-only: they don't compile for iOS. Platform bits live in `core:testing` or in a platform test source set. |
| A Room or file test named `*Test` | `*IntegrationTest`, or it breaks the host run (CI). |
| A `*IntegrationTest` in a module without `android.device.test` | Apply the plugin, or it never runs on Android. |
| Reusing one database across tests, or not closing it | Build and close per test (`withDao { }`, or `@BeforeTest` / `@AfterTest`). |
| Asserting request order when production code sends in parallel | Assert on the *set* of requests, not the order. |
| `Dispatchers.IO` in production code, `Dispatchers.setMain` games in data tests | Production takes `AppDispatchers`; tests pass `TestAppDispatchers(...)`. |
| Faking the repository or data source in an integration test | That's a unit test: move it. |
| `Clock.System.now()` (or `System.currentTimeMillis()`) in production | Inject `kotlin.time.Clock`; use `TestClock`. |
| Reaching for Robolectric to "speed things up" | Move to unit (with fakes) or run on device/simulator. |
| Only running the suite on one platform | Run both `connectedAndroidDeviceTest` and `iosSimulatorArm64Test`: the SQLite build, HTTP engine (OkHttp / Darwin) and threading differ. |

## Checklist: a new integration test

- [ ] It crosses a real boundary and fakes nothing inside the device; otherwise it's a unit test.
- [ ] `commonTest`, with `implementation(projects.core.testing)`.
- [ ] HTTP through `TestServer` + `testHttpClient(server, this)`; Room through `inMemoryDatabaseBuilder` / `fileDatabaseBuilder` + `buildDatabase`; files in a unique temp path; time through `TestClock`.
- [ ] Every database closed and every file deleted, per test.
- [ ] Named `*IntegrationTest` when it needs the device (Room, files, Keystore); `*Test` when it only uses `TestServer` / `TestClock`. Method names without spaces.
- [ ] The module applies `android.device.test` when it has an `*IntegrationTest`.
- [ ] Failure modes from [How to enumerate](#how-to-enumerate-the-test-cases-for-an-integration), including the error shapes and retries for a remote data source, and a migration test for every schema bump.
- [ ] Green on the host (`testAndroidHostTest`), an Android device/emulator (`connectedAndroidDeviceTest`) and the iOS simulator (`iosSimulatorArm64Test`).
