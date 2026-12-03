---
name: kmp-integration-testing
description: |
  Integration testing for Kotlin Multiplatform (Android + iOS) - wire real production classes together (real repositories, real DAOs, real data sources) and only swap test doubles at the boundaries that leave the device: Ktor MockEngine for HTTP, in-memory Room (bundled SQLite driver) for storage, fake Clock. Tests live in commonTest and run on the iOS simulator and as Android device tests (no Robolectric). An integration test crosses at least one I/O / process / external-state boundary. Use this skill whenever writing or reviewing tests that touch a database, network, file system, or system clock. Trigger on phrases like "integration test", "test the repository with Room", "in-memory Room", "Room.inMemoryDatabaseBuilder", "MockEngine", "test sync", "test offline-first", "test the data layer", "test the DAO", or "test with a real database".
---

# KMP Integration Testing

## What is an integration test (sharp definition)

An integration test:

- Crosses **at least one** I/O / process / external-state boundary.
- Wires **real** production classes together inside the device — real repositories, real DAOs, real data sources, real mappers, real domain logic.
- Swaps test doubles **only at the boundaries that leave the device**: Ktor `MockEngine` for HTTP, in-memory Room for storage (a real engine but acceptable as the persistence boundary), fake `Clock`.

Examples:

- ✅ `ArticleRepositoryImpl` + real `ArticleRemoteDataSourceImpl` + real `ArticleLocalDataSourceImpl` + in-memory Room + `MockEngine` → integration.
- ✅ `ArticleDao` + in-memory Room → integration (real SQLite engine even if data lives in RAM).
- ✅ A migration test on `AppDatabase` → integration.
- ✅ `SignInViewModel` + real `SignInUseCase` + real `AuthRepositoryImpl` + real `AuthRemoteDataSourceImpl` + `TestServer` → integration (the network boundary is crossed, even though the test starts at the ViewModel).
- ❌ `ArticleRepositoryImpl` + fake remote + fake local → unit (no I/O boundary crossed).

### When to switch to a different skill

- The test runs entirely in-memory with no I/O → use **kmp-unit-testing**.
- The test exercises Compose UI on a device or simulator → use **kmp-ui-testing**.

---

## Tools

The libraries are listed in `kmp-mobile-app-template` §Approved stack. Here that means `kotlin.test`, Kotest assertions, Turbine, Ktor `MockEngine` for the network boundary, in-memory Room with `BundledSQLiteDriver` for storage, and a fake `Clock` + test `AppDispatchers` from `core:testing`. Tests run on the iOS simulator (`iosSimulatorArm64Test`) and as Android device tests (`connectedAndroidDeviceTest`).

---

## What "boundary" means — the rule

Inside the device, **everything is real**. At the device boundary, **everything is faked**.

| Boundary | Replacement |
|---|---|
| Network (HTTP) | `TestServer` + `testHttpClient(server, this)` from `core:testing`: Ktor `MockEngine` under the real `createHttpClient` |
| Storage (DB) | `inMemoryDatabaseBuilder<AppDatabase>()` from `core:testing` — an in-memory Room database built per platform (see below) |
| Time | Inject `TestClock` from `core:testing`, never read `Clock.System.now()` directly in production |
| File system | A temp directory under okio's `FileSystem.SYSTEM_TEMPORARY_DIRECTORY`, created in `@BeforeTest` and deleted in `@AfterTest` |

If you find yourself faking a *repository* in an integration test, the test is actually a unit test — move it.

---

## How to enumerate the test cases for an integration

Same discipline as unit tests, framed for collaboration:

> **"How could this collaboration break?"**

Default checklist:

- Malformed network response (missing field, wrong type, partial JSON).
- HTTP error status (4xx, 5xx) and how the cache reacts.
- Network timeout / `IOException`.
- Concurrent writer + reader on the same DAO.
- Partial DB write (e.g., parent insert succeeds, child insert fails — does rollback work?).
- Transient failure → retry succeeds (if the production code retries).
- Cache-vs-source-of-truth divergence: stale local row, fresh remote row, which wins?
- Time-driven behavior (token expiry, debounce window) using a fake `Clock`.
- Schema migration paths (every DB version bump gets a migration test against the exported schema).
- Unknown enum / unknown discriminator in DTOs.

Stop when you cannot name another collaboration failure mode without changing the contract.

---

## Repository + in-memory Room

The in-memory builder is the only platform-specific part (Android needs a `Context`, iOS does not), and it already lives in `core:testing` as `expect inline fun <reified T : RoomDatabase> inMemoryDatabaseBuilder()`. Finish it exactly like production, with `buildAppDatabase(…)` from `core:database` (bundled driver + query dispatcher), passing test dispatchers:

```kotlin
// commonTest of the module under test; commonTest { implementation(projects.core.testing) }
private fun TestScope.createDatabase(): AppDatabase =
    inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)))
```

`allowMainThreadQueries()` does not exist with the bundled driver and is not needed — all DAO functions are `suspend`.

**Migration tests** need a database that is written by the old schema and then reopened, so they use a file instead: `testDatabasePath(fileName)` (deletes any old file) and `fileDatabaseBuilder<AppDatabase>(path)`, both in `core:testing`. Write the old version with the bundled driver (`BundledSQLiteDriver().open(path)`, the old `createSql` from `schemas/…/<n>.json`, some rows, `PRAGMA user_version = <n>`), then open `AppDatabase` and assert the rows survived. Keep the old SQL as a constant and check it against the exported JSON in a host test (`AppDatabaseMigrationIntegrationTest` + `ExportedSchemaTest` in `core:database` show the pattern). `room3-testing`'s `MigrationTestHelper` isn't used: its constructors differ per platform and need the schema files at runtime.

```kotlin
class ArticleDaoIntegrationTest {
    @Test
    fun replaceAll_swapsTheCachedPageAtomically() = runTest {
        val db = createDatabase()
        try {
            val dao = db.articleDao()
            dao.observeArticles().test {
                awaitItem().shouldBeEmpty()
                dao.replaceAll(listOf(anArticleEntity("1"), anArticleEntity("2")), nextPage = 2)
                awaitItem().map { it.id } shouldContainExactly listOf("1", "2")
            }
        } finally {
            db.close()
        }
    }
}
```

Always `db.close()` when the test ends. In-memory does not mean leak-free. Test names without spaces: these run as Android device tests. A test-only `@Database` in `commonTest` works too (the `room` plugin runs KSP on test compilations); `core/database/src/commonTest/…/InMemoryDatabaseIntegrationTest.kt` is the reference.

---

## Repository + Ktor MockEngine

`core:testing` provides the network boundary: `TestServer(vararg responses)` records every request and answers in order (the last response repeats), and `testHttpClient(server, this)` builds the **production** `createHttpClient` on top of it (no tokens, test base URL, virtual-time retries). `respondJson(body, status)` sends a JSON response.

```kotlin
@Test
fun refresh_parsesTheResponse_andStoresItLocally() = runTest {
    val server = TestServer({ respondJson("""{"success":true,"payload":{"items":[{"id":"1","title":"Hello"}],"next":2}}""") })
    val db = createDatabase()
    val repository = ArticleRepositoryImpl(
        remote = ArticleRemoteDataSourceImpl(testHttpClient(server, this)),
        local = ArticleLocalDataSourceImpl(db.articleDao()),
        cache = FakeArticleCacheStore(),
        clock = TestClock(),
    )

    repository.refresh() shouldBe Result.Success(Unit)
    repository.observeArticles().first().map { it.id } shouldContainExactly listOf("1")
    server.requests.single().url.encodedPath shouldBe "/articles"
    db.close()
}
```

`server.requests` holds every request (URL, method, headers, body). Assert on it — it's free coverage.

Every remote data source impl also gets the two error shapes the backend can send (`kmp-network` §Envelope):

```kotlin
@Test
fun `an error envelope becomes DataError Api with its code and field`() = runTest {
    val server = TestServer({
        respondJson(
            """{"success":false,"correlationId":"c-1","errors":{"code":"VALIDATION_ERROR","details":[{"message":"Taken","type":"username"}]}}""",
            HttpStatusCode.UnprocessableEntity,
        )
    })
    val remote = AuthRemoteDataSourceImpl(testHttpClient(server, this))

    remote.signIn(aSignInRequest()) shouldBe Result.Failure(DataError.Api("VALIDATION_ERROR", "Taken", field = "username", correlationId = "c-1"))
}

@Test
fun `a non-envelope error body falls back to the HTTP status`() = runTest {
    val server = TestServer({ respond("<html>Bad gateway</html>", HttpStatusCode.BadGateway) })
    val remote = ArticleRemoteDataSourceImpl(testHttpClient(server, this))

    remote.fetchPage(page = 1) shouldBe Result.Failure(DataError.Network.SERVER_ERROR)
}
```

Retries are part of the client. Assert on `server.requests.size` that a failing POST is sent exactly once (POST is never retried).

---

## Multi-layer integration

Wire the full data layer to test offline-first behavior end-to-end:

```kotlin
@Test
fun `cached rows are served first, then replaced by the refresh`() = runTest {
    db.articleDao().replaceAll(listOf(anArticleEntity("1", title = "Local")), nextPage = null)
    engine.respondWith("""{"items":[{"id":"1","title":"Remote"}],"next":null}""")

    repository.observeArticles().test {
        awaitItem().single().title shouldBe "Local"
        repository.refresh()
        awaitItem().single().title shouldBe "Remote"
    }
}
```

Real `RemoteDataSource` + real `LocalDataSource` + real `Repository`. Only `MockEngine` and the in-memory Room are stand-ins.

---

## Where integration tests live and run

Integration tests are written once in **`commonTest`** and run on both platforms:

| Test touches | Android | iOS |
|---|---|---|
| Only `MockEngine` and/or a fake `Clock` | Host JVM — `testAndroidHostTest` | `iosSimulatorArm64Test` |
| Room (in-memory) | **Device test** — `connectedAndroidDeviceTest` | `iosSimulatorArm64Test` |

Room on the Android target needs a real `Context`, so Room-touching tests cannot run on the Android host JVM (that would require Robolectric). Two conventions keep them out of the host run:

1. **Name the class `*IntegrationTest`.** The `kmp.library` convention plugin excludes that pattern from host test tasks (see **kmp-build-logic**):
   ```kotlin
   tasks.withType<Test>().configureEach {
       filter {
           excludeTestsMatching("*IntegrationTest")
           isFailOnNoMatchingTests = false
       }
   }
   ```
   `Test` tasks are only the JVM host tests — device tests and iOS tests are unaffected.
2. **Apply `android.device.test`** to the module, so the test also runs as `connectedAndroidDeviceTest`. On the host JVM, `inMemoryDatabaseBuilder()` would fail (no instrumentation), which is why rule 1 matters.

An integration test is done when it is green on the iOS simulator **and** on an Android device/emulator.

---

## No Robolectric

Do not use Robolectric in this project. If you reach for it, the test is either:

- A unit test (move it to `kmp-unit-testing` and replace Android dependencies with fakes), or
- An integration test that must run on a real device/emulator (Android) and the simulator (iOS).

Robolectric simulates the framework just well enough to mislead — failures don't reproduce on device, and passing tests can mask real-device bugs.

---

## Mutation testing here is opt-in

`kotlin-mutation-testing` works on integration tests too, but the per-test cost is high (Room boots, MockEngine spins up). Don't auto-apply it the way the unit-testing skill does.

Reach for it when:

- An integration suite covers a high-value flow (auth, payments, sync correctness).
- You suspect specific tests are passing without exercising the contract.

Run on demand, not as a default step.

---

## Anti-patterns

| Anti-pattern | What to do instead |
|---|---|
| Real network hitting a real server | Always replace with `MockEngine`. |
| `MockWebServer`, `AndroidJUnit4`, `ApplicationProvider`, or `java.*` in `commonTest` | JVM/Android-only — they don't compile for iOS. Platform bits live in `core:testing` (`inMemoryDatabaseBuilder()`). |
| Reusing the same in-memory DB across tests without `close()` | Build and close per test in `@BeforeTest` / `@AfterTest`. |
| Asserting `MockEngine` request order when production code parallelizes | Assert on the *set* of requests, not the order. |
| Letting production code use `Dispatchers.IO` directly | Production code uses injected `AppDispatchers`; tests pass the test ones from `core:testing`. |
| Faking the repository in an integration test | That's a unit test — move it. |
| Reading `Clock.System.now()` (or `System.currentTimeMillis()`) in production | Inject a `kotlin.time.Clock`; use a fake in tests. |
| Reaching for Robolectric to "speed things up" | Move to unit (with fakes) or run on device/simulator. |
| Only running the suite on one platform | Run both `connectedAndroidDeviceTest` and `iosSimulatorArm64Test` — the SQLite driver, HTTP engine, and threading differ. |
