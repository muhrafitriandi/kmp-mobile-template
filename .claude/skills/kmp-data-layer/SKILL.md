---
name: kmp-data-layer
description: |
  Data layer for this Kotlin Multiplatform (Android + iOS) template - data sources vs repositories, offline-first repositories with Room as the single source of truth, remote data sources (<Noun>RemoteDataSourceImpl) and local data sources (<Noun>LocalDataSourceImpl) that return Result, request/response DTOs, Room 3 entities/DAOs/migrations, typed DataStore stores (kotlinx.serialization JSON, corruption handling, StateFlow cache), mappers, offline-first pagination, caching policy, token storage in SecureStore, and the platform builders (Room, DataStore path). Use this skill whenever writing or reviewing a repository, data source, request/response model, DTO, Room entity, DAO, migration, DataStore store, settings, mapper, or token storage. Trigger on phrases like "create a repository", "data source", "RepositoryImpl", "DataSourceImpl", "DTO", "request model", "response model", "Room", "entity", "DAO", "migration", "DataStore", "settings store", "preferences", "mapper", "offline-first", "pagination", "cache", or "token storage".
---

# KMP Data Layer

Layer rules (what data may import, the observe-vs-command contract, model types) are owned by `kmp-clean-architecture`. Error types are owned by `kmp-error-handling`. The HTTP client, the envelope and `safeApiCall` are owned by `kmp-network`. The libraries come from `kmp-mobile-app-template` §Approved stack. All code lives in `commonMain`. The only platform pieces are the Room builder, the DataStore path and `SecureStore`, each a few lines in `androidMain`/`iosMain`.

---

## Data source vs repository

- **Data source**: wraps **one** source (the API, Room, one DataStore file). It is the **error boundary**: its implementation catches exceptions and returns `Result<…, DataError.Remote>` or `Result<…, DataError.Local>`.
- **Repository**: **coordinates** data sources (network → Room, cache policy) and implements the domain interface. It only combines `Result`s. It never touches `HttpClient` or a DAO and never writes `try`/`catch`.

Every data source and repository is an `interface` plus an `<Interface>Impl`. **Implementations are never named after a library or technique** (no `Ktor…`, `Room…`, `DataStore…`, `OfflineFirst…`): the interface says what it is, `Impl` says it's the implementation, and the technology is a detail of the constructor. Decision: [ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md).

---

## Shape of a feature's data module

```text
feature/articles/data/src/commonMain/kotlin/com/yandey/kmplate/feature/articles/data/
├── remote/
│   ├── ArticleRemoteDataSource.kt       internal interface
│   ├── ArticleRemoteDataSourceImpl.kt   uses HttpClient + safeApiCall
│   ├── ArticlesEndpoints.kt             paths + query names (kmp-network §Endpoints)
│   └── model/
│       ├── request/CreateCommentRequest.kt
│       └── response/ArticlePageResponse.kt, ArticleDto.kt
├── local/
│   ├── ArticleLocalDataSource.kt        internal interface
│   ├── ArticleLocalDataSourceImpl.kt    uses ArticleDao + safeDbCall
│   ├── ArticleCacheStore.kt             internal interface (DataStore metadata, optional)
│   └── ArticleCacheStoreImpl.kt
├── mapper/ArticleMappers.kt             Response/Dto.toEntity(), Entity.toDomain(), Params.toRequest()
├── repository/ArticleRepositoryImpl.kt  @Single internal
└── di/ArticlesDataModule.kt
```

Entities and DAOs live in `core:database` under the feature's package (`…core.database.articles`).

---

## Network models

| Model | Name | Purpose |
| --- | --- | --- |
| Request body | `<Action>Request` | what we send: `CreateCommentRequest`, `LoginRequest` |
| Response payload | `<Name>Response` | the envelope's `payload` for one endpoint: `ArticlePageResponse`, `LoginResponse` |
| Nested object | `<Name>Dto` | a reusable object inside a request or response: `ArticleDto`, `AuthorDto` |

- All are `internal @Serializable data class`, with `@SerialName` on every property and defaults for optional fields. They never leave the data module.
- The envelope (`BaseResponse<T>`) is **not** declared per feature. `safeApiCall` unwraps it, so a feature only declares the payload type (`kmp-network` §Envelope).
- Domain inputs with three or more fields arrive as `<Action>Params` (domain) and map with `Params.toRequest()` in `mapper/`.

## Remote data source

```kotlin
internal interface ArticleRemoteDataSource {
    suspend fun fetchPage(page: Int): Result<ArticlePageResponse, DataError.Remote>
    suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote>
}

@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {

    override suspend fun fetchPage(page: Int): Result<ArticlePageResponse, DataError.Remote> =
        safeApiCall { client.get(ArticlesEndpoints.ARTICLES) { parameter(ArticlesEndpoints.Query.PAGE, page) } }

    override suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote> =
        safeApiCall<Unit> { client.post(ArticlesEndpoints.COMMENTS) { setBody(request) } }
}
```

- One interface per backend resource. The repository depends on the interface, never on `HttpClient`.
- Every call goes through `safeApiCall` (envelope) or `safeRawApiCall` (no envelope). Nothing else in the feature catches exceptions.
- Base URL, headers, auth, retries and timeouts are configured once in `core:network`. A data source sets only what is specific to its endpoint.

## Local data source (Room 3, in `core:database`)

```kotlin
internal interface ArticleLocalDataSource {
    fun observeArticles(): Flow<List<ArticleEntity>>
    fun observeEndReached(): Flow<Boolean>
    suspend fun replaceAll(articles: List<ArticleEntity>, nextPage: Int?): EmptyResult<DataError.Local>
    suspend fun appendPage(articles: List<ArticleEntity>, nextPage: Int?): EmptyResult<DataError.Local>
    suspend fun nextPage(): Result<Int?, DataError.Local>
}

@Factory
internal class ArticleLocalDataSourceImpl(private val dao: ArticleDao) : ArticleLocalDataSource {
    override fun observeArticles() = dao.observeAll()
    override fun observeEndReached() = dao.observeEndReached()
    override suspend fun replaceAll(articles: List<ArticleEntity>, nextPage: Int?) = safeDbCall { dao.replaceAll(articles, nextPage) }
    override suspend fun appendPage(articles: List<ArticleEntity>, nextPage: Int?) = safeDbCall { dao.appendPage(articles, nextPage) }
    override suspend fun nextPage() = safeDbCall { dao.nextPage() }
}
```

- Entities store primitives (epoch millis, not `Instant`). Keep an explicit `position` column when the server's order matters.
- DAO reads for the UI return `Flow`. One-shot reads and writes are `suspend`. **No blocking DAO functions**, because they don't compile for iOS.
- Writes with several steps are `@Transaction` DAO functions (`replaceAll`, `appendPage`).
- No `LiveData`, `Cursor`, `SupportSQLiteDatabase`, `SupportSQLiteQuery` or `allowMainThreadQueries()` (none exists with the bundled driver on iOS). Use the `SQLiteConnection`/`SQLiteDriver` APIs.

```kotlin
// core:database — commonMain. Each version bump adds an AutoMigration (or a manual Migration) and a migration test.
@Database(
    entities = [ArticleEntity::class, ArticlePageStateEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],   // v1: articles, v2: article_page_state
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> { override fun initialize(): AppDatabase }

// Built in core:database (live code): generic, so they exist before AppDatabase does
fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildAppDatabase(dispatchers: AppDispatchers): T  // BundledSQLiteDriver + dispatchers.io
inline fun <reified T : RoomDatabase> databaseBuilder(context: Context, fileName: String = DatabaseFiles.APP_DATABASE)  // androidMain
inline fun <reified T : RoomDatabase> databaseBuilder(fileName: String = DatabaseFiles.APP_DATABASE)                    // iosMain (Documents)

// Koin: core:database's di/PlatformDatabaseBindings (androidMain / iosMain) build the one AppDatabase this way;
// CoreDatabaseModule provides each DAO from it.
databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)
```

**Migrations**: prefer `autoMigrations`. Write a manual `Migration` only when the auto-migration can't express the change: override `migrate(connection: SQLiteConnection)` (not the `SupportSQLiteDatabase` overload) and run each statement with `connection.execSQL(...)`. Every schema change after the first release needs a migration test (`kmp-integration-testing`). Schemas are exported to `core/database/schemas` by the `room` plugin.

---

## DataStore (typed, in `core:datastore`)

Use DataStore only for **small, structured settings and metadata**: theme mode, onboarding done, last refresh time. Lists of records go to Room. Secrets go to `SecureStore`.

The template uses **typed DataStore** (`DataStore<T>` with a kotlinx.serialization JSON serializer), not Preferences DataStore. One `@Serializable` class per file gives defaults, atomic `copy` updates and compile-checked fields instead of loose string keys. Protobuf (as in Android-only projects) isn't used, because protobuf-javalite doesn't run on iOS. Decision: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

```kotlin
// core:datastore — commonMain
internal val DataStoreJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

abstract class JsonDataStoreSerializer<T>(
    override val defaultValue: T,
    private val serializer: KSerializer<T>,
) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T = try {
        DataStoreJson.decodeFromString(serializer, source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException("Cannot read ${serializer.descriptor.serialName}", e)
    }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(DataStoreJson.encodeToString(serializer, t))
    }
}

fun <T> createDataStore(serializer: JsonDataStoreSerializer<T>, dispatchers: AppDispatchers, producePath: () -> String): DataStore<T> =
    DataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, serializer, producePath = { producePath().toPath() }),
        corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },   // a corrupt file resets to defaults
        scope = CoroutineScope(dispatchers.io + SupervisorJob()),
    )
// androidMain: dataStorePath(context, fileName)   → filesDir
// iosMain:     dataStorePath(fileName)            → Documents
```

A store, end to end (app settings, e.g. in `feature:settings:data`):

```kotlin
@Serializable
internal data class AppSettingsPreferences(                // stored shape: data layer only
    @SerialName("themeMode") val themeMode: String = "SYSTEM",
    @SerialName("onboardingDone") val onboardingDone: Boolean = false,
)

internal object AppSettingsSerializer :
    JsonDataStoreSerializer<AppSettingsPreferences>(AppSettingsPreferences(), AppSettingsPreferences.serializer())

internal interface AppSettingsStore {
    val settings: StateFlow<AppSettings>                   // domain model
    suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<DataError.Local>
}

@Single  // one instance per file
internal class AppSettingsStoreImpl(
    @Named("app_settings") private val dataStore: DataStore<AppSettingsPreferences>,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : AppSettingsStore {
    override val settings: StateFlow<AppSettings> = dataStore.data
        .map { it.toDomain() }
        .stateIn(appScope, SharingStarted.Eagerly, AppSettingsPreferences().toDomain())

    override suspend fun update(transform: (AppSettings) -> AppSettings) =
        safeDataStoreCall { dataStore.updateData { stored -> transform(stored.toDomain()).toPreferences() } }
}
```

- **One file per concern**, named `"<feature>_<name>.json"` (`app_settings.json`), provided once with a `@Named` qualifier. Create exactly one `DataStore` instance per file.
- The stored class is `internal` and separate from the domain model, just like DTOs and entities. Enums are stored as `String` and mapped with a safe fallback, so an unknown value can't corrupt the file.
- The `StateFlow` (`stateIn(appScope, Eagerly)`) gives synchronous reads after startup without a preload registry. When the first frame depends on a value (theme), `:composeApp` waits for `dataStore.data.first()` behind the splash screen.
- `@SerialName` values are a storage format. Never rename one without a migration (`DataMigration`).
- `safeDataStoreCall` (in `core:datastore`) is `safeDbCall`'s twin: it catches `IOException` and returns `DataError.Local` (`DISK_FULL` for "No space left", otherwise `UNKNOWN`). The serializer also turns a JSON value of the wrong type (`IllegalArgumentException`) into a `CorruptionException`, so the file is reset instead of failing every read.

---

## Repository (offline-first)

```kotlin
@Single // owns the Mutex → one instance; ArticleRepository is bound automatically
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    private val cache: ArticleCacheStore,
    private val clock: Clock,
) : ArticleRepository {
    private val mutex = Mutex()

    override fun observeArticles(): Flow<List<Article>> =
        local.observeArticles().map { rows -> rows.map { it.toDomain() } }

    override suspend fun refresh(): EmptyResult<ArticlesError> = mutex.withLock {
        remote.fetchPage(page = 1)
            .flatMap { page -> local.replaceAll(page.items.map { it.toEntity() }, nextPage = page.next) }
            .onSuccess { cache.setLastRefresh(clock.now()) }
            .mapError(::toArticlesError)
    }

    private fun toArticlesError(error: DataError): ArticlesError =
        if (error is DataError.Api && error.code == "SUBSCRIPTION_REQUIRED") ArticlesError.SubscriptionRequired
        else ArticlesError.Data(error)

    private companion object { val CACHE_TTL = 15.minutes }
}
```

- Constructor parameters are interfaces only: data sources, stores and `Clock`.
- Caching policy (TTL, refresh-if-stale) lives here, with its constants in a `companion object`.
- Mapping: `Response/Dto.toEntity()` when writing, `Entity.toDomain()` when reading. Nothing else crosses the boundary. Data the user creates on the device (a draft, a local note) is written with `<Domain>.toEntity()`; a domain model is never stored or sent as-is, so a Room column or a JSON field can change without touching the domain.
- **Room is the single source of truth.** The repository writes network results into Room, and the ViewModel only ever observes the Room `Flow` through a use case. It never observes a network response directly, so offline, refresh and a second screen all show the same data.
- Backend error codes the feature cares about are promoted to `<Feature>Error` cases here, so presentation never compares strings.
- One-shot calls (login, submit) are `suspend` functions returning `Result`, **not** a `Flow` that emits once.

### Offline-first pagination (page or cursor APIs)

1. The repository exposes `observeItems(): Flow<List<T>>` and `observeEndReached(): Flow<Boolean>` from Room.
2. `refresh()` fetches page 1 and **replaces** the cache. `loadNextPage()` fetches the stored next page and **appends**.
3. The next-page pointer and `endReached` are stored in a page-state table, written **in the same transaction** as the items.
4. A `Mutex` makes refresh and load-more run one at a time.
5. The ViewModel ignores `LoadMore` while refreshing, while already loading, when the list is empty, or once the end is reached.
6. The screen sends `LoadMore` when the last visible item is within 5 items of the end.

AndroidX Paging 3 needs an ADR first, including proof that it supports KMP with Room 3 at our versions.

---

## Token storage

Tokens live in **`SecureStore`** (`core:security`: Keychain generic-password items, `AfterFirstUnlockThisDeviceOnly`, on iOS; AES-256-GCM with a Keystore key over a private SharedPreferences file on Android, not the deprecated `EncryptedSharedPreferences`). A lost Keystore key clears the store and returns `Failure(NOT_FOUND)`, so the caller signs the user out instead of crashing, behind a `TokenProvider` that the Ktor `Auth` plugin (and the optional envelope token capture, `kmp-network`) use. Tokens never go in DataStore, Room, logs or build config.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Remote data source | `<Noun>RemoteDataSource` / `<Noun>RemoteDataSourceImpl` | `ArticleRemoteDataSourceImpl` |
| Local data source | `<Noun>LocalDataSource` / `<Noun>LocalDataSourceImpl` | `ArticleLocalDataSourceImpl` |
| DataStore store | `<Noun>Store` / `<Noun>StoreImpl`, stored class `<Noun>Preferences` | `AppSettingsStoreImpl` |
| Repository | `<Noun>Repository` / `<Noun>RepositoryImpl` | `ArticleRepositoryImpl` |
| Request / response / nested | `<Action>Request` / `<Name>Response` / `<Name>Dto` | `LoginRequest`, `ArticlePageResponse` |
| Entity / DAO | `<Noun>Entity` / `<Noun>Dao` | `ArticleEntity` |
| Endpoints | `<Feature>Endpoints` | `ArticlesEndpoints` |
| Mapper | `to<Target>()` extension | `toEntity()`, `toDomain()`, `toRequest()` |

## Checklist

- [ ] The domain interface exists first (`kmp-clean-architecture`).
- [ ] Request/response/DTO classes are `internal` with `@SerialName` everywhere. Entities and DAO are in `core:database`, registered in `AppDatabase`.
- [ ] Every data source and repository is an interface plus `…Impl`; no class is named after a library.
- [ ] Remote impls call `safeApiCall`/`safeRawApiCall`; local impls call `safeDbCall`/`safeDataStoreCall`; repositories contain no `try`/`catch`.
- [ ] The repository is `@Single internal`, uses only interfaces + `Clock`, and maps errors to `<Feature>Error`.
- [ ] Platform pieces exist in **both** `androidMain` and `iosMain`.
- [ ] Tests: repository + mappers (`kmp-unit-testing` with fakes), data source impls with `MockEngine` and DAO + migrations (`kmp-integration-testing`).
