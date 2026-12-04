---
name: kmp-data-layer
description: |
  Data layer for this Kotlin Multiplatform (Android + iOS) template - data sources vs repositories, offline-first repositories with Room as the single source of truth, remote data sources (<Noun>RemoteDataSourceImpl, safeApiCall / safeRawApiCall) and local data sources (<Noun>LocalDataSourceImpl, safeDbCall) that return Result, request/response DTOs, Room 3 entities/DAOs/migrations in core:database, typed DataStore stores (kotlinx.serialization JSON, corruption handling, StateFlow cache, platform providers), mappers, offline-first pagination with a page-state table, caching policy (refreshIfStale, TTL), token storage in SecureStore, the platform builders (Room, DataStore path), and how a data module is wired (Gradle, Koin). Use this skill whenever writing or reviewing a repository, data source, request/response model, DTO, Room entity, DAO, migration, DataStore store, settings, mapper, or token storage. Trigger on phrases like "create a repository", "data source", "RepositoryImpl", "DataSourceImpl", "DTO", "request model", "response model", "Room", "entity", "DAO", "migration", "DataStore", "settings store", "preferences", "mapper", "offline-first", "pagination", "page state", "load more", "cache", "refreshIfStale", "TTL", or "token storage".
---

# KMP Data Layer

Ownership of neighbouring topics:

- Layer rules (what data may import, the observe-vs-command contract, the three model types): `kmp-clean-architecture`. The domain stays pure Kotlin: no `java.*` (`kotlin.time`, `kotlin.uuid.Uuid`, kotlinx-datetime instead).
- `Result`, `DataError`, `<Feature>Error`, who catches what: `kmp-error-handling`.
- `HttpClient`, engines, the envelope, `safeApiCall` / `safeRawApiCall`, headers, endpoints: `kmp-network`.
- Koin annotations and qualifiers: `kmp-di-koin`. Module dependency rules: `kmp-module-structure`. Convention plugins: `kmp-build-logic`.
- Libraries: `kmp-mobile-app-template` §Approved stack.

All data code lives in `commonMain`. The only platform pieces are the Room builder, the DataStore path and `SecureStore` (all already in the core modules), plus a feature's DataStore providers, each a few lines in **both** `androidMain` and `iosMain`.

The examples use the reference feature `articles` (`feature/articles/*`, live code). New features are copied from it; a new project deletes it afterwards (`docs/NEW_PROJECT.md` §3). The rules below hold for every feature.

---

## Data source vs repository

- **Data source**: wraps **one** source (the API, the feature's DAO, one DataStore file). It is the **error boundary**: its implementation catches exceptions (through `safeApiCall`, `safeRawApiCall`, `safeDbCall`, `safeDataStoreCall`) and returns `Result<…, DataError.Remote>` or `Result<…, DataError.Local>`.
- **Repository**: implements the domain interface and **coordinates** data sources (network → Room, cache policy, paging). It only combines `Result`s. It never touches `HttpClient`, a DAO or a `DataStore` and never writes `try`/`catch`.

Every data source and repository is an `interface` plus an `<Interface>Impl`. **Implementations are never named after a library or technique** (no `Ktor…`, `Room…`, `DataStore…`, `OfflineFirst…`): the interface says what it is, `Impl` says it's the implementation, and the technology is a detail of the constructor. Decision: [ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md).

The repository **interface** lives in `feature:<name>:domain` (`repository/`); data source interfaces stay `internal` in the data module, because only the repository uses them.

---

## Shape of a feature's data module

```text
feature/<name>/data/
├── build.gradle.kts
└── src/
    ├── commonMain/kotlin/com/yandey/kmplate/feature/<name>/data/
    │   ├── remote/
    │   │   ├── <Noun>RemoteDataSource.kt        internal interface
    │   │   ├── <Noun>RemoteDataSourceImpl.kt    HttpClient + safeApiCall / safeRawApiCall
    │   │   ├── <Name>Endpoints.kt               paths + query names (kmp-network §Endpoints)
    │   │   └── model/
    │   │       ├── request/<Action>Request.kt   (only if the feature sends a body)
    │   │       └── response/<Name>Response.kt, <Name>Dto.kt
    │   ├── local/
    │   │   ├── <Noun>LocalDataSource.kt         internal interface
    │   │   ├── <Noun>LocalDataSourceImpl.kt     DAO + safeDbCall
    │   │   ├── <Noun>Store.kt                   (optional) internal interface, typed DataStore
    │   │   └── <Noun>StoreImpl.kt               (optional)
    │   ├── mapper/<Noun>Mappers.kt              toEntity(), toDomain(), toRequest(), …
    │   ├── repository/<Noun>RepositoryImpl.kt   @Single internal
    │   └── di/<Name>DataModule.kt               @Module @ComponentScan @Configuration
    ├── androidMain/…/di/Platform<Name>DataBindings.android.kt   (only with a DataStore store)
    ├── iosMain/…/di/Platform<Name>DataBindings.ios.kt           (only with a DataStore store)
    └── commonTest/…                             mappers, repository (fakes), remote impl (TestServer)
```

Entities and DAOs live in `core:database` under the feature's package (`com.yandey.kmplate.core.database.<name>`), never in the feature (there is no feature database module, see `kmp-module-structure`).

`articles` has `remote/`, `local/` (Room only), `mapper/`, `repository/`, `di/` and no request model or store: its refresh time lives in the page-state row, because it must change in the same transaction as the items. Use a DataStore store only for metadata that is independent of Room rows.

---

## Network models

| Model | Name | Purpose |
| --- | --- | --- |
| Request body | `<Action>Request` | what we send: `CreateCommentRequest`, `LoginRequest` |
| Response payload | `<Name>Response` | one endpoint's payload (the envelope's `payload`, or the whole body without an envelope): `ArticlePageResponse`, `LoginResponse` |
| Nested object | `<Name>Dto` | a reusable object inside a request or response: `ArticleDto`, `AuthorDto` |

```kotlin
// feature/articles/data — remote/model/response (live code)
@Serializable
internal data class ArticlePageResponse(
    @SerialName("next") val next: String? = null,
    @SerialName("results") val results: List<ArticleDto> = emptyList(),
)

@Serializable
internal data class ArticleDto(
    @SerialName("id") val id: Long,
    @SerialName("title") val title: String = "",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("published_at") val publishedAt: String,   // ISO-8601 text; parsed in the mapper
    // …
)
```

- All are `internal @Serializable data class`, with `@SerialName` on every property and defaults for optional fields. They never leave the data module.
- Keep server types raw (dates as `String`, enums as `String`): parsing happens in the mapper, with a fallback, so one bad field never fails the whole page with `SERIALIZATION`.
- The envelope (`BaseResponse<T>`) is **not** declared per feature. `safeApiCall` unwraps it, so a feature only declares the payload type (`kmp-network` §Envelope).
- Domain inputs with three or more fields arrive as `<Action>Params` (domain) and map with `Params.toRequest()` in `mapper/`.

---

## Remote data source

Pick the boundary by the endpoint's response shape:

- `safeApiCall<T>`: the backend wraps responses in the envelope. Returns the unwrapped payload, or the envelope's error as `DataError.Api`. For an endpoint without a payload use `safeApiCall<Unit>`, which gives an `EmptyResult<DataError.Remote>`.
- `safeRawApiCall<T>`: no envelope (third-party or public APIs). Returns the body as `T`.

```kotlin
// feature/articles/data — remote/ (live code): a public API without an envelope
internal interface ArticleRemoteDataSource {
    suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote>
}

@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {
    override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
        client.get(ArticlesEndpoints.ARTICLES) {
            parameter(ArticlesEndpoints.Query.LIMIT, limit)
            parameter(ArticlesEndpoints.Query.OFFSET, offset)
        }
    }
}
```

```kotlin
// The same shape against an envelope backend (illustrative: a comments resource)
internal interface CommentRemoteDataSource {
    suspend fun fetchComments(articleId: Long): Result<CommentPageResponse, DataError.Remote>
    suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote>
}

@Factory
internal class CommentRemoteDataSourceImpl(private val client: HttpClient) : CommentRemoteDataSource {
    override suspend fun fetchComments(articleId: Long): Result<CommentPageResponse, DataError.Remote> =
        safeApiCall { client.get(CommentsEndpoints.articleComments(articleId)) }

    override suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote> =
        safeApiCall<Unit> { client.post(CommentsEndpoints.COMMENTS) { setBody(request) } }
}
```

- One interface per backend resource. The repository depends on the interface, never on `HttpClient`.
- Every call goes through `safeApiCall` or `safeRawApiCall`. Nothing else in the feature catches exceptions.
- Paths and query names are constants in `<Name>Endpoints`, relative to the environment's base URL. Base URL, headers, auth, retries and timeouts are configured once in `core:network`; a data source sets only what is specific to its endpoint.
- `@Factory`: a remote data source is stateless.

---

## Room 3 (in `core:database`)

Room 3 lives in `androidx.room3.*`. Only `core:database` applies the `room` convention plugin (Room 3, KSP for every target incl. test compilations, bundled SQLite, schema export; see `kmp-build-logic`).

### Entities and DAOs

```kotlin
// core/database — articles/ (live code)
@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: Long,
    val title: String,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    @ColumnInfo(name = "published_at_millis") val publishedAtMillis: Long,
    val position: Int,
    // …
)

/** One row: where the list continues and when page 1 was loaded. Written in the same transaction as the items. */
@Entity(tableName = "article_page_state")
data class ArticlePageStateEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "next_offset") val nextOffset: Int?,          // null once the end is reached
    @ColumnInfo(name = "refreshed_at_millis") val refreshedAtMillis: Long,
) {
    companion object { const val SINGLE_ROW_ID = 0 }
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY position")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id")
    fun observeById(id: Long): Flow<ArticleEntity?>

    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    fun observePageState(): Flow<ArticlePageStateEntity?>

    @Query("SELECT * FROM article_page_state WHERE id = ${ArticlePageStateEntity.SINGLE_ROW_ID}")
    suspend fun pageState(): ArticlePageStateEntity?

    @Transaction
    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        deleteAll()
        upsert(articles)
        upsertPageState(state)
    }

    @Transaction
    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        upsert(articles)
        upsertPageState(state)
    }

    @Query("DELETE FROM articles") suspend fun deleteAll()
    @Upsert suspend fun upsert(articles: List<ArticleEntity>)
    @Upsert suspend fun upsertPageState(state: ArticlePageStateEntity)
}
```

- Entities and DAOs are **public** (the feature's data module reads them) and live in `core.database.<feature>`.
- Table and column names are `snake_case` (`tableName`, `@ColumnInfo`). They are a storage format: renaming one is a migration.
- Entities store primitives: epoch millis (`Long`), not `Instant`; enums as `String`. Keep an explicit `position` column when the server's order matters.
- Reads for the UI return `Flow`. One-shot reads and writes are `suspend`. **Every DAO function is `suspend` or returns `Flow`**: blocking DAO functions don't compile for iOS.
- Writes with several steps are `@Transaction` DAO functions. Use `@Upsert` for server data that can arrive twice.
- No `LiveData`, `Cursor`, `SupportSQLiteDatabase`, `SupportSQLiteQuery` or `allowMainThreadQueries()` (none exists with the bundled driver on iOS). Use the `SQLiteConnection` / `SQLiteDriver` APIs.

### The database and its builders

```kotlin
// core/database — commonMain (live code)
/** v1: articles. v2: article_page_state. */
@Database(
    entities = [ArticleEntity::class, ArticlePageStateEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
}

@Suppress("KotlinNoActualForExpect")   // Room's KSP processor generates the actuals
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

// Generic, so tests can build their own @Database the same way (kmp-integration-testing)
fun <T : RoomDatabase> RoomDatabase.Builder<T>.buildAppDatabase(dispatchers: AppDispatchers): T =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(dispatchers.io).build()

object DatabaseFiles { const val APP_DATABASE = "app.db" }

// androidMain: the app's private database directory
inline fun <reified T : RoomDatabase> databaseBuilder(context: Context, fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T>
// iosMain: the app's Documents directory
inline fun <reified T : RoomDatabase> databaseBuilder(fileName: String = DatabaseFiles.APP_DATABASE): RoomDatabase.Builder<T>

// core/database — di/PlatformDatabaseBindings.android.kt (iOS: same without the context)
@Single
fun appDatabase(@Provided context: Context, dispatchers: AppDispatchers): AppDatabase =
    databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)

// core/database — di/CoreDatabaseModule.kt: one provider per DAO
@Single
fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
```

There is **one** `AppDatabase` for the app. Never call `Dispatchers.IO` or build a second database in a feature.

### Adding an entity (or a table to an existing feature)

1. Entity and DAO in `core/database/src/commonMain/…/core/database/<feature>/`.
2. Add the entity to `@Database(entities = …)` and an `abstract fun <noun>Dao()` to `AppDatabase`.
3. Bump `version`, add `AutoMigration(from = n, to = n + 1)` (or a manual `Migration`), and append the version to the KDoc log (`vN: …`).
4. Add `@Single fun <noun>Dao(database: AppDatabase)` to `CoreDatabaseModule`.
5. Build once so the new schema JSON is exported to `core/database/schemas/<AppDatabase FQN>/<version>.json`, and commit it. Migration tests write old versions from hand-written SQL; `ExportedSchemaTest` (`androidHostTest`) checks that SQL against the exported JSON, so add a check there for every old version you write by hand.
6. Tests: a DAO integration test and a migration test (`kmp-integration-testing` §DAO + in-memory Room, §Migration tests).

**Migrations**: prefer `autoMigrations` (add an `AutoMigrationSpec` when Room asks, for renames and deletions). Write a manual `Migration` only when the auto-migration can't express the change: override `migrate(connection: SQLiteConnection)` (not the `SupportSQLiteDatabase` overload) and run each statement with `connection.execSQL(...)`. Never edit an exported schema or reuse a version number; every schema change needs a migration and its test.

---

## Local data source

```kotlin
// feature/articles/data — local/ (live code)
internal interface ArticleLocalDataSource {
    fun observeArticles(): Flow<List<ArticleEntity>>
    fun observeArticle(id: Long): Flow<ArticleEntity?>
    fun observePageState(): Flow<ArticlePageStateEntity?>

    /** Null before the first successful refresh. */
    suspend fun pageState(): Result<ArticlePageStateEntity?, DataError.Local>
    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local>
    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity): EmptyResult<DataError.Local>
}

@Factory
internal class ArticleLocalDataSourceImpl(private val dao: ArticleDao) : ArticleLocalDataSource {
    override fun observeArticles() = dao.observeAll()
    override fun observeArticle(id: Long) = dao.observeById(id)
    override fun observePageState() = dao.observePageState()
    override suspend fun pageState() = safeDbCall { dao.pageState() }
    override suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) = safeDbCall { dao.replaceAll(articles, state) }
    override suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) = safeDbCall { dao.appendPage(articles, state) }
}
```

- Every `suspend` call goes through `safeDbCall` (`SQLITE_FULL` → `DISK_FULL`, anything else → `UNKNOWN`, `CancellationException` rethrown).
- `Flow` reads are passed through as they are: an observe stream doesn't return `Result` (`kmp-clean-architecture` §Repositories: observe vs command).
- It speaks entities; mapping to the domain happens in the repository.
- `@Factory`: the state is in the database, not in the class.

---

## DataStore (typed, `core:datastore`)

Use DataStore only for **small, structured settings and metadata**: theme mode, onboarding done, a sync cursor that isn't tied to Room rows. Lists of records go to Room. Secrets go to `SecureStore`.

The template uses **typed DataStore** (`DataStore<T>` with a kotlinx.serialization JSON serializer, artifact `datastore-core-okio`), not Preferences DataStore. One `@Serializable` class per file gives defaults, atomic `copy` updates and compile-checked fields instead of loose string keys. Protobuf isn't used, because protobuf-javalite doesn't run on iOS. Decision: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

### What `core:datastore` provides (live code)

```kotlin
// commonMain
internal val DataStoreJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

abstract class JsonDataStoreSerializer<T>(
    override val defaultValue: T,
    private val serializer: KSerializer<T>,
) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T = try {
        DataStoreJson.decodeFromString(serializer, source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    } catch (e: IllegalArgumentException) {   // a JSON value of the wrong type
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(DataStoreJson.encodeToString(serializer, t))
    }
}

fun <T> createDataStore(serializer: JsonDataStoreSerializer<T>, dispatchers: AppDispatchers, producePath: () -> String): DataStore<T> =
    DataStoreFactory.create(
        storage = OkioStorage(fileSystem = systemFileSystem, serializer = serializer, producePath = { producePath().toPath() }),
        corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },   // a corrupt file resets to defaults
        scope = CoroutineScope(dispatchers.io + SupervisorJob()),
    )

internal expect val systemFileSystem: FileSystem          // FileSystem.SYSTEM per platform
object DataStoreFiles { const val EXTENSION = ".json" }

suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local>

// androidMain: filesDir (not the cache dir)        // iosMain: Documents
fun dataStorePath(context: Context, fileName: String): String
fun dataStorePath(fileName: String): String
```

`core:datastore` has **no Koin module**: each feature creates its own files.

### A store, end to end (illustrative: app settings in `feature:settings:data`)

```kotlin
// commonMain — local/
@Serializable
internal data class AppSettingsPreferences(                // stored shape: data layer only
    @SerialName("themeMode") val themeMode: String = ThemeMode.SYSTEM.name,
    @SerialName("onboardingDone") val onboardingDone: Boolean = false,
)

internal object AppSettingsSerializer :
    JsonDataStoreSerializer<AppSettingsPreferences>(AppSettingsPreferences(), AppSettingsPreferences.serializer())

internal object SettingsFiles {
    const val APP_SETTINGS = "settings_app" + DataStoreFiles.EXTENSION   // "<feature>_<name>.json"
}

internal interface AppSettingsStore {
    val settings: StateFlow<AppSettings>                   // domain model
    suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<DataError.Local>
}

@Single  // holds the StateFlow: one instance
internal class AppSettingsStoreImpl(
    @Named(KoinQualifiers.APP_SETTINGS_STORE) private val dataStore: DataStore<AppSettingsPreferences>,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : AppSettingsStore {
    override val settings: StateFlow<AppSettings> = dataStore.data
        .map { it.toDomain() }
        .stateIn(appScope, SharingStarted.Eagerly, AppSettingsPreferences().toDomain())

    override suspend fun update(transform: (AppSettings) -> AppSettings) =
        safeDataStoreCall { dataStore.updateData { stored -> transform(stored.toDomain()).toPreferences() } }.asEmptyResult()
}

// commonMain — mapper/: enums stored as String, read with a safe fallback
internal fun AppSettingsPreferences.toDomain() = AppSettings(
    themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM,
    onboardingDone = onboardingDone,
)
internal fun AppSettings.toPreferences() = AppSettingsPreferences(themeMode = themeMode.name, onboardingDone = onboardingDone)
```

```kotlin
// androidMain — di/PlatformSettingsDataBindings.android.kt
@Single
@Named(KoinQualifiers.APP_SETTINGS_STORE)
internal fun appSettingsDataStore(@Provided context: Context, dispatchers: AppDispatchers): DataStore<AppSettingsPreferences> =
    createDataStore(AppSettingsSerializer, dispatchers) { dataStorePath(context, SettingsFiles.APP_SETTINGS) }

// iosMain — di/PlatformSettingsDataBindings.ios.kt
@Single
@Named(KoinQualifiers.APP_SETTINGS_STORE)
internal fun appSettingsDataStore(dispatchers: AppDispatchers): DataStore<AppSettingsPreferences> =
    createDataStore(AppSettingsSerializer, dispatchers) { dataStorePath(SettingsFiles.APP_SETTINGS) }
```

- **One file per concern**, named `"<feature>_<name>.json"` from a constant, created **exactly once** (`@Single`): a second `DataStore` on the same file throws.
- Every `DataStore<T>` binding has a `@Named` qualifier, a constant added to `KoinQualifiers` in `core:common` (`APP_SETTINGS_STORE = "app_settings_store"`). Koin can't tell `DataStore<A>` from `DataStore<B>` (type erasure), and qualifier names are never string literals (`kmp-di-koin`).
- The provider functions sit in the scanned package (`…feature.<name>.data.di`) in **both** `androidMain` and `iosMain`.
- The stored class is `internal` and separate from the domain model, just like DTOs and entities. Enums are stored as `String` and mapped with a safe fallback, so an unknown value can't corrupt the file.
- Adding a field with a default is safe (`ignoreUnknownKeys`, `encodeDefaults`). `@SerialName` values are a storage format: renaming or reinterpreting one needs a `DataMigration`. `createDataStore` takes no migrations yet: the first store that needs one adds `migrations: List<DataMigration<T>> = emptyList()` to it in `core:datastore` (passed on to `DataStoreFactory.create`), with an integration test.
- The `StateFlow` (`stateIn(appScope, Eagerly)`) gives synchronous reads after startup without a preload registry. When the first frame depends on a value (theme), `:composeApp` should wait for `dataStore.data.first()` behind the splash screen instead of flashing the default.
- `safeDataStoreCall` is `safeDbCall`'s twin: it catches `IOException` and returns `DataError.Local` (`DISK_FULL` for "No space left", otherwise `UNKNOWN`). A bug in the update lambda still crashes. A corrupt file never reaches it: the serializer turns it into a `CorruptionException`, and the handler resets the file to defaults.

---

## Repository (offline-first)

```kotlin
// feature/articles/data — repository/ (live code)
@Single // owns the Mutex: one instance; ArticleRepository is bound automatically
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    private val clock: Clock,
) : ArticleRepository {
    private val mutex = Mutex()

    override fun observeArticles(): Flow<List<Article>> = local.observeArticles().map { rows -> rows.map { it.toDomain() } }

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override fun observeEndReached(): Flow<Boolean> =
        local.observePageState().map { it != null && it.nextOffset == null }.distinctUntilChanged()

    override suspend fun refresh(): EmptyResult<ArticlesError> = mutex.withLock { loadFirstPage() }

    override suspend fun refreshIfStale(): EmptyResult<ArticlesError> = mutex.withLock {
        val refreshedAt = local.pageState().getOrNull()?.refreshedAtMillis?.let(Instant::fromEpochMilliseconds)
        // A clock that went backwards (refreshedAt in the future) counts as stale too.
        val fresh = refreshedAt != null && clock.now() - refreshedAt in 0.minutes..<CACHE_TTL
        if (fresh) Result.Success(Unit) else loadFirstPage()
    }

    override suspend fun loadNextPage(): EmptyResult<ArticlesError> = mutex.withLock {
        val state = when (val read = local.pageState()) {
            is Result.Failure -> return@withLock Result.Failure(ArticlesError.Data(read.error))
            is Result.Success -> read.data ?: return@withLock loadFirstPage()   // nothing cached yet
        }
        val offset = state.nextOffset ?: return@withLock Result.Success(Unit)   // end reached
        remote.fetchPage(offset, PAGE_SIZE)
            .flatMap { page -> local.appendPage(page.toEntities(offset), state.copy(nextOffset = page.nextOffset(offset))) }
            .mapError(::toArticlesError)
    }

    private suspend fun loadFirstPage(): EmptyResult<ArticlesError> = remote.fetchPage(offset = 0, limit = PAGE_SIZE)
        .flatMap { page ->
            local.replaceAll(
                page.toEntities(0),
                ArticlePageStateEntity(nextOffset = page.nextOffset(0), refreshedAtMillis = clock.now().toEpochMilliseconds()),
            )
        }
        .mapError(::toArticlesError)

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}
```

- `@Single internal`. Constructor parameters are interfaces only: data sources, stores and the injected `kotlin.time.Clock` (never `Clock.System`; Konsist's `CodingRulesTest` fails `./gradlew check`).
- **Room is the single source of truth.** The repository writes network results into Room, and the ViewModel only observes the Room `Flow` through a use case. It never observes a network response, so offline, refresh and a second screen all show the same data.
- Observe functions return `Flow<Domain>` and never fail. Commands (`refresh`, `loadNextPage`, login, submit) are `suspend` functions returning `Result` / `EmptyResult<<Feature>Error>`, **not** a `Flow` that emits once.
- Caching policy (TTL, refresh-if-stale) lives here, with its constants in a `companion object`. Compare times from the injected `Clock` and treat a future timestamp as stale.
- A `Mutex` runs commands that write the same rows one at a time, so a load-more can't append to a list a refresh is replacing.
- Errors are wrapped once, at the end of the chain (`mapError`), into the feature's error type.

Backend error codes the feature reacts to are promoted to `<Feature>Error` cases here, so presentation never compares strings. With an envelope backend (illustrative):

```kotlin
private fun toCommentsError(error: DataError): CommentsError =
    if (error is DataError.Api && error.code == ApiCodes.SUBSCRIPTION_REQUIRED) CommentsError.SubscriptionRequired
    else CommentsError.Data(error)

private object ApiCodes { const val SUBSCRIPTION_REQUIRED = "SUBSCRIPTION_REQUIRED" }
```

### Offline-first pagination (offset, page or cursor APIs)

1. Items and a **single-row page-state table** (next offset / page / cursor, last refresh time) live in Room. The pointer is written **in the same `@Transaction`** as the items.
2. The repository exposes `observeItems(): Flow<List<T>>` and `observeEndReached(): Flow<Boolean>`, derived from the page state (state exists and the pointer is null).
3. `refresh()` fetches the first page and **replaces** the cache. `loadNextPage()` fetches from the stored pointer and **appends**; with no state yet it loads the first page, and with a null pointer it does nothing.
4. The mapper computes the next pointer and ends paging on the last page **and on an empty page**, so a misbehaving server can't make paging loop.
5. Items get a `position` (offset + index) so the server's order survives across pages; `@Upsert` updates an item the server moved between pages in place.
6. A `Mutex` makes refresh and load-more run one at a time.
7. The ViewModel ignores `LoadMore` while refreshing, while already loading, when the list is empty, or once the end is reached. The screen sends `LoadMore` when the last visible item is within 5 items of the end.

AndroidX Paging 3 needs an ADR first, including proof that it supports KMP with Room 3 at our versions.

---

## Mappers

```kotlin
// feature/articles/data — mapper/ArticleMappers.kt (live code)
internal fun ArticleDto.toEntity(position: Int) = ArticleEntity(
    id = id,
    title = title.trim(),
    imageUrl = imageUrl?.takeIf { it.isNotBlank() },
    publishedAtMillis = Instant.parseOrNull(publishedAt)?.toEpochMilliseconds() ?: 0,   // unreadable date sorts as the epoch
    position = position,
    // …
)

internal fun ArticlePageResponse.toEntities(offset: Int) = results.mapIndexed { index, dto -> dto.toEntity(offset + index) }

/** Null on the last page, or an empty one, so paging can't loop. */
internal fun ArticlePageResponse.nextOffset(offset: Int): Int? = if (next == null || results.isEmpty()) null else offset + results.size

internal fun ArticleEntity.toDomain() = Article(id = id, title = title, publishedAt = Instant.fromEpochMilliseconds(publishedAtMillis), /* … */)
```

- `internal` top-level `to<Target>()` extensions in `mapper/<Noun>Mappers.kt`. Pure: no I/O, no `Clock`, no DI (pass values such as `position` or a timestamp in).
- Directions: `Response/Dto.toEntity()` when writing server data, `Entity.toDomain()` when reading, `Params.toRequest()` when sending, `Preferences.toDomain()` / `Domain.toPreferences()` for stores. Data the user creates on the device (a draft, a local note) is written with `<Domain>.toEntity()`. A domain model is never stored or sent as-is, so a Room column or a JSON field can change without touching the domain.
- Mappers are where server data gets cleaned: trim text, blank → `null`, unparsable dates and unknown enum values → a documented fallback. Nothing throws on bad server data.
- Mapping happens in the data layer only. UI models are mapped in presentation (`kmp-presentation-mvi`).

---

## Token storage

Tokens live in **`SecureStore`** (`core:security`): Keychain generic-password items with `AfterFirstUnlockThisDeviceOnly` on iOS; AES-256-GCM with an Android Keystore key over a private SharedPreferences file on Android (not the deprecated `EncryptedSharedPreferences`).

```kotlin
interface SecureStore {
    /** Success(null) when there is none. Failure(NOT_FOUND) means stored values were lost (key invalidated). */
    suspend fun get(key: String): Result<String?, DataError.Local>
    suspend fun put(key: String, value: String): EmptyResult<DataError.Local>
    suspend fun remove(key: String): EmptyResult<DataError.Local>
    suspend fun clear(): EmptyResult<DataError.Local>   // e.g. on sign-out
}
```

- A lost Keystore key clears the store and returns `Failure(NOT_FOUND)`, so the caller signs the user out instead of crashing.
- The Ktor `Auth` plugin reads tokens through `TokenProvider` (`core:network`: `current()`, single-flight `refresh()`, `null` = signed out). The template binds `SignedOutTokenProvider` in `:composeApp` (no `Authorization` header). An auth feature implements `TokenProvider` on top of `SecureStore` in its data module and deletes `SignedOutTokenProvider`. Optional token capture from the envelope: `kmp-network` §Token rotation.
- Key names are constants in the auth data module. Tokens never go in DataStore, Room, logs or build config.

---

## Wiring a data module

```kotlin
// feature/<name>/data/build.gradle.kts (articles, live code)
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.articles.domain)
            implementation(projects.core.network)
            implementation(projects.core.database)
            // implementation(projects.core.datastore) / (projects.core.security) only when used
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
        }
    }
}
```

```kotlin
// di/ArticlesDataModule.kt (live code)
@Module
@ComponentScan("com.yandey.kmplate.feature.articles.data")
@Configuration
class ArticlesDataModule
```

- Allowed dependencies of `feature:x:data`: its own domain, shared `domain:*` / `data:*`, `core:common`, `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability`. Never presentation modules, UI cores, Compose or another feature (`checkModuleDependencies` fails `./gradlew check`; `kmp-module-structure`).
- Annotations: data sources `@Factory`; repositories and stores `@Single`; construction logic (a `DataStore` file) as provider functions; platform providers in `androidMain` / `iosMain`.
- Add the module to `:composeApp` (`implementation`) and `coverage/build.gradle.kts`, and make `KoinGraphTest` resolve any binding nothing else resolves yet (`kmp-di-koin`).

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Remote data source | `<Noun>RemoteDataSource` / `<Noun>RemoteDataSourceImpl` | `ArticleRemoteDataSourceImpl` |
| Local data source | `<Noun>LocalDataSource` / `<Noun>LocalDataSourceImpl` | `ArticleLocalDataSourceImpl` |
| DataStore store | `<Noun>Store` / `<Noun>StoreImpl`, stored class `<Noun>Preferences`, serializer `<Noun>Serializer` | `AppSettingsStoreImpl` |
| Repository | `<Noun>Repository` (domain) / `<Noun>RepositoryImpl` (data) | `ArticleRepositoryImpl` |
| Request / response / nested | `<Action>Request` / `<Name>Response` / `<Name>Dto` | `LoginRequest`, `ArticlePageResponse` |
| Entity / DAO | `<Noun>Entity` / `<Noun>Dao`; page state `<Noun>PageStateEntity` | `ArticleEntity`, `ArticlePageStateEntity` |
| Table / column | `snake_case` | `article_page_state`, `published_at_millis` |
| Endpoints | `<Feature>Endpoints` | `ArticlesEndpoints` |
| DataStore file | `"<feature>_<name>.json"` constant | `SettingsFiles.APP_SETTINGS` |
| Mapper | `to<Target>()` extension | `toEntity()`, `toDomain()`, `toRequest()` |
| Platform providers | `di/Platform<Name>DataBindings.{android,ios}.kt` | `PlatformSettingsDataBindings.android.kt` |
| DI module | `<Name>DataModule` | `ArticlesDataModule` |

## Checklist

- [ ] The domain interface, models and `<Feature>Error` exist first (`kmp-clean-architecture`, `kmp-error-handling`).
- [ ] Request/response/DTO classes are `internal @Serializable` with `@SerialName` everywhere and defaults for optional fields.
- [ ] Entities and DAO are in `core:database/<feature>/`, registered in `AppDatabase` (version bump + migration + KDoc log), the DAO provided in `CoreDatabaseModule`, the schema JSON exported and committed.
- [ ] Every DAO function is `suspend` or returns `Flow`; multi-step writes are `@Transaction`.
- [ ] Every data source and repository is an interface plus `…Impl`; no class is named after a library.
- [ ] Remote impls call `safeApiCall` / `safeRawApiCall`; local impls call `safeDbCall` / `safeDataStoreCall`; repositories contain no `try`/`catch`.
- [ ] The repository is `@Single internal`, uses only interfaces + the injected `Clock`, exposes Room `Flow`s for reads and `Result` for commands, and maps errors to `<Feature>Error`.
- [ ] Mappers are pure, `internal`, and tolerate bad server data.
- [ ] Each DataStore file: a file-name constant, a `KoinQualifiers` constant, one `@Single` provider in **both** `androidMain` and `iosMain` (`internal`, because it returns `internal` types; the template has no store yet, so confirm the first one with `./gradlew :androidApp:assembleDebug` and the iOS build).
- [ ] No hardcoded paths, query names, error codes, qualifiers or TTLs outside constants.
- [ ] Gradle deps match the allowed matrix; the module is in `:composeApp` and `coverage`; `./gradlew :androidApp:assembleDebug` passes (Koin graph check).
- [ ] Tests: mappers and repository with fakes (`kmp-unit-testing`); remote impls with `TestServer` + `testHttpClient`, DAO and migrations with in-memory Room, stores with a temp file (`kmp-integration-testing`).
