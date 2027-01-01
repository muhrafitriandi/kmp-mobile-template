---
name: kmp-data-layer
description: |
  Data layer for this KMP (Android + iOS) project - data sources vs repositories, offline-first repositories with Room as the single source of truth, remote data sources (safeApiCall / safeRawApiCall) and local data sources (safeDbCall) returning Result, request/response DTOs, Room 3 entities, DAOs and migrations in core:database, typed DataStore stores, mappers, offline-first pagination, caching (refreshIfStale, TTL, injected Clock), token storage in SecureStore, and wiring a data module. Use it when writing or reviewing a repository, data source, DTO, entity, DAO, migration, DataStore store or mapper. Not for HTTP client plumbing (kmp-network) or the Result type (kmp-error-handling). Trigger on "create a repository", "data source", "RepositoryImpl", "DTO", "request model", "response model", "Room", "entity", "DAO", "migration", "DataStore", "Preferences DataStore", "mapper", "offline-first", "pagination", "Paging 3", "cache", "refreshIfStale", "safeDbCall", "EncryptedSharedPreferences", or "token storage".
---

# KMP Data Layer

All data code lives in `commonMain` and runs on Android and iOS: a feature's data module (`feature:<name>:data`) plus the shared storage in `core:database`, `core:datastore` and `core:security`. The only platform pieces are the Room builder, `SecureStore` (both in the core modules) and the app's `AppDirectories` (`:composeApp`); a feature's data module is common code only, DataStore stores included. The domain the data layer implements stays pure Kotlin: no `java.*` (`kotlin.time`, `kotlin.uuid.Uuid`, kotlinx-datetime instead).

> For layer rules (what data may import, the observe-vs-command contract, the three model types), see **kmp-clean-architecture**; for `Result`, `DataError`, `<Feature>Error` and who catches what, **kmp-error-handling**; for `HttpClient`, the envelope, `safeApiCall` / `safeRawApiCall`, headers and endpoints, **kmp-network**; for Koin annotations and qualifiers, **kmp-di-koin**; for module dependency rules, **kmp-module-structure**; for convention plugins, **kmp-build-logic**; for background, deferred and periodic work (tasks a repository schedules or a handler runs), **kmp-background-work**; for tests, **kmp-unit-testing** and **kmp-integration-testing**; for the approved libraries, **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General Kotlin / data-layer practice: true in any codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist `CodingRulesTest` in `:architecture-test`, `checkModuleDependencies`, the Koin compiler plugin and `KoinGraphTest`, the `room` convention plugin and the migration tests), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks code in `core:database`, `core:datastore`, `core:security` and `core:network`, which every project keeps. **Abridged** blocks drop lines marked `// …`. In code, `<base package>` stands for your project's root package.
- **`articles`** examples (`feature/articles/data`, the `Article*` entities in `core:database`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature; the names are the reference feature's.
- `feature:settings` (`AppSettingsStore`, a preloaded store) and `feature:registration` (`ProfileStore`) are the live DataStore examples. Every other name (the comments backend, `ApiCodes`) is **illustrative**.

Versions in use when this skill was last checked: Room 3.0.3, androidx.sqlite 2.7.1, DataStore 1.3.0, kotlinx-serialization 1.13.0, Ktor 3.6.2. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact (`commonMain`) | Added by |
| --- | --- | --- |
| `@Entity`, `@Dao`, `@Database`, `RoomDatabase` (`androidx.room3.*`), `BundledSQLiteDriver` | `androidx.room3:room3-runtime`, `androidx.sqlite:sqlite-bundled`, KSP `room3-compiler` | `room` convention plugin, only in `core:database` |
| `KeyValueStore<T>`, `PreloadedKeyValueStore<T>`, `KeyValueStoreFactory`, `JsonDataStoreSerializer`, `safeDataStoreCall` | `androidx.datastore:datastore-core-okio`, `core:datastore` | `core:datastore`; a feature adds `projects.core.datastore` |
| `@Serializable`, `@SerialName` | `kotlinx-serialization-json` | `serialization` convention plugin |
| `HttpClient`, `safeApiCall`, `safeRawApiCall` | Ktor bundle `ktor-common`, `core:network` | `core:network` |
| `SecureStore` | `core:security` | `core:security` |
| Paging 3, Proto DataStore | **not available** ([Paging](#paging), [DataStore](#datastore-typed-coredatastore)) | — |

---

## Principles

- **[Project] The data source is the error boundary.** It catches through `safeApiCall` / `safeRawApiCall` / `safeDbCall` / `safeDataStoreCall` and returns `Result`; nothing else in a feature catches ([Data source vs repository](#data-source-vs-repository)).
- **[Project] The repository coordinates, never catches.** It combines `Result`s from data sources and never touches `HttpClient`, a DAO or a `DataStore`.
- **[Project] Room is the single source of truth.** The network fills Room; the UI observes Room ([Repository (offline-first)](#repository-offline-first)).
- **[Project] Observe → `Flow`, command → `Result`.** Observe streams never fail; commands are `suspend` functions returning `Result` / `EmptyResult` (**kmp-clean-architecture**).
- **[Project] No class is named after a library or technique.** An interface plus `<Interface>Impl` ([ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md)).

---

## Data source vs repository

- **[Project] Data source**: wraps **one** source (the API, the feature's DAO, one DataStore file). It is the **error boundary**: its implementation catches exceptions (through `safeApiCall`, `safeRawApiCall`, `safeDbCall`, `safeDataStoreCall`) and returns `Result<…, DataError.Remote>` or `Result<…, DataError.Local>`.
- **[Project] Repository**: implements the domain interface and **coordinates** data sources (network → Room, cache policy, paging). It only combines `Result`s. It never touches `HttpClient`, a DAO or a `DataStore` and never writes `try`/`catch`.
- **[Project]** Every data source and repository is an `interface` plus an `<Interface>Impl`. **Implementations are never named after a library or technique** (no `Ktor…`, `Room…`, `DataStore…`, `OfflineFirst…`): the interface says what it is, `Impl` says it's the implementation, and the technology is a detail of the constructor. Decision: [ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md).
- **[Project]** The repository **interface** lives in `feature:<name>:domain` (`repository/`); data source interfaces stay `internal` in the data module, because only the repository uses them.

---

## Shape of a feature's data module

```text
feature/<name>/data/
├── build.gradle.kts
└── src/
    ├── commonMain/kotlin/<base package>/feature/<name>/data/
    │   ├── remote/
    │   │   ├── <Noun>RemoteDataSource.kt        internal interface
    │   │   ├── <Noun>RemoteDataSourceImpl.kt    HttpClient + safeApiCall / safeRawApiCall
    │   │   ├── resource/<ApiResource>.kt        typed request URLs (kmp-network skill, "Resources" section)
    │   │   └── model/
    │   │       ├── request/<Action>Request.kt   (only if the feature sends a body)
    │   │       └── response/<Name>Response.kt, <Name>Dto.kt
    │   ├── local/
    │   │   ├── <Noun>LocalDataSource.kt         internal interface
    │   │   ├── <Noun>LocalDataSourceImpl.kt     DAO + safeDbCall
    │   │   ├── <Noun>Preferences.kt             (optional) stored class, serializer, file name (DataStore)
    │   │   └── <Noun>Store.kt                   (optional) @Single internal class <Noun>Store
    │   ├── mapper/<Noun>Mappers.kt              toEntity(), toDomain(), toRequest(), …
    │   ├── repository/<Noun>RepositoryImpl.kt   @Single internal
    │   └── di/<Name>DataModule.kt               @Module @ComponentScan @Configuration
    └── commonTest/…                             mappers, repository (fakes), remote impl (TestServer)
```

- **[Project]** Entities and DAOs live in `core:database` under the feature's package (`<base package>.core.database.<name>`), never in the feature: there is no feature database module (**kmp-module-structure**).
- **[Project]** `articles` has `remote/`, `local/` (Room only), `mapper/`, `repository/`, `di/` and no request model or store: its refresh time lives in the page-state row, because it must change in the same transaction as the items. Use a DataStore store only for metadata that is independent of Room rows.

---

## Network models

| Model | Name | Purpose |
| --- | --- | --- |
| Request body | `<Action>Request` | what we send: `CreateCommentRequest`, `LoginRequest` (illustrative) |
| Response payload | `<Name>Response` | one endpoint's payload (the envelope's `payload`, or the whole body without an envelope): `ArticlePageResponse` |
| Nested object | `<Name>Dto` | a reusable object inside a request or response: `ArticleDto` |

```kotlin
// articles — feature/articles/data/.../remote/model/response/ (abridged)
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
    @Serializable(ApiDateSerializer::class) @SerialName("published_at") val publishedAt: Instant? = null,
    // …
)
```

- **[Project]** All are `internal @Serializable data class`, with `@SerialName` on every property and defaults for optional fields. They never leave the data module.
- **[Project]** Missing values get their fallback **once, in the DTO default**, never again in the mapper. The shared `Json` (`HttpClientFactory.kt`) has `explicitNulls = false` and `coerceInputValues = true`, so an absent key and a `null` for a non-null property with a default both decode to that default. A mapper then reads `dto.title`, not `dto.title ?: ""`. Keep a property nullable only when "absent" means something different to the domain (`imageUrl: String? = null` → no image). Don't add `orEmpty()`-style extensions to `core:common` either: the stdlib already has them for `String?`, `List?`, `Set?`, `Map?` and `Sequence?`, for the few places (UI text, log messages) that need one. Konsist (`CodingRulesTest.dataMappers_neverRepeatDtoDefaults`) fails on `?: ""` or `?: emptyList()` / `emptyMap()` / `emptySet()` in a data module's `mapper/` package.
- **[Kotlin]** Keep enums raw (`String`): parsing happens in the mapper, with a fallback, so one bad field never fails the whole page with `SERIALIZATION`.
- **[Project] A date field is annotated, never parsed.** `ApiDates` (`core:network/serialization`) names the backend's formats once, ISO 8601 and milliseconds as shipped; change it there for the whole app.

  | The backend sends | DTO field | Shown with (`LocaleFormat`, **kmp-presentation-mvi**) |
  | --- | --- | --- |
  | `"2026-12-25T14:30:45+07:00"`, `"…Z"`, `1798209045000` | `@Serializable(ApiDateSerializer::class) val createdAt: Instant? = null` | `date(createdAt)` or `dateTime(createdAt, deviceHourCycle())`, in the reader's time zone |
  | `"2027-01-25"` (a due date, a birthday) | `@Serializable(ApiDaySerializer::class) val dueDate: LocalDate? = null` | `date(dueDate)`, the same day everywhere |

  Each takes a `DateDisplay` for another look: `date(dueDate, DateDisplay.Pattern("dd/MM/yyyy"))`. Never keep a day as an `Instant`: it shows as the day before further west.
- **[Project] A second backend gets its own `DateInput`** (`core:common/date`) with the formats it uses, tried in order: `Iso`, `Rfc1123`, `EpochSeconds` or `EpochMillis`, `Pattern("dd/MM/yyyy HH:mm")`, `Custom` for month names. `zone` is the backend's, for text without an offset. A DTO field uses it through an `object : DateSerializer(…)` or `DaySerializer(…)` and is an `Instant?` or `LocalDate?`: null when missing or unreadable, never 1970. The entity, the domain model and the screen keep it nullable. Where the reason matters, keep the field a `String?` and call `DateInput.parse` or `parseDay`, which returns a `DateParseError`. Konsist (`CodingRulesTest.featureData_readsTheBackendsDates_throughADateInput`) fails on `Instant.parse` and the like in a feature's data module.
- **[Project]** The envelope (`BaseResponse<T>`) is **not** declared per feature. `safeApiCall` unwraps it, so a feature only declares the payload type (**kmp-network** [Envelope](../kmp-network/SKILL.md#envelope-baseresponset)).
- **[Project]** Domain inputs with three or more fields arrive as `<Action>Params` (domain) and map with `Params.toRequest()` in `mapper/`.

---

## Remote data source

Pick the boundary by the endpoint's response shape:

- `safeApiCall<T>`: the backend wraps responses in the envelope. Returns the unwrapped payload, or the envelope's error as `DataError.Api`. For an endpoint without a payload use `safeApiCall<Unit>`, which gives an `EmptyResult<DataError.Remote>`.
- `safeRawApiCall<T>`: no envelope (third-party or public APIs). Returns the body as `T`.

```kotlin
// articles — remote/ArticleRemoteDataSource.kt + ArticleRemoteDataSourceImpl.kt (abridged): a public API without an envelope
internal interface ArticleRemoteDataSource {
    suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote>
}

@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {
    override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> = safeRawApiCall {
        client.get(Articles(limit = limit, offset = offset))
    }
}
```

```kotlin
// Illustrative — the same shape against an envelope backend (a comments resource)
internal interface CommentRemoteDataSource {
    suspend fun fetchComments(articleId: Long): Result<CommentPageResponse, DataError.Remote>
    suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote>
}

@Factory
internal class CommentRemoteDataSourceImpl(private val client: HttpClient) : CommentRemoteDataSource {
    override suspend fun fetchComments(articleId: Long): Result<CommentPageResponse, DataError.Remote> =
        safeApiCall { client.get(Comments(articleId = articleId)) }

    override suspend fun createComment(request: CreateCommentRequest): EmptyResult<DataError.Remote> =
        safeApiCall<Unit> { client.post(Comments()) { setBody(request) } }
}
```

- **[Project]** One interface per backend resource. The repository depends on the interface, never on `HttpClient`.
- **[Project]** Every call goes through `safeApiCall` or `safeRawApiCall`. Nothing else in the feature catches exceptions.
- **[Project]** URLs come from `internal` resources in `remote/resource/`, relative to the environment's base URL (**kmp-network** [Resources](../kmp-network/SKILL.md#resources)); no string URL in a data source. Base URL, headers, auth, retries and timeouts are configured once in `core:network`; a data source sets only what is specific to its endpoint.
- **[Project]** `@Factory`: a remote data source is stateless.

---

## Room 3 (in `core:database`)

**[Project]** Room 3 lives in `androidx.room3.*`. Only `core:database` applies the `room` convention plugin (Room 3, KSP for every target incl. test compilations, bundled SQLite, schema export; **kmp-build-logic**).

### Entities and DAOs

```kotlin
// articles — core/database/.../articles/ArticleEntity.kt, ArticlePageStateEntity.kt (abridged: KDoc and some columns)
@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: Long,
    val title: String,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    @ColumnInfo(name = "published_at_millis") val publishedAtMillis: Long?,
    val position: Int,
    // …
)

@Entity(tableName = "article_page_state")
data class ArticlePageStateEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "next_offset") val nextOffset: Int?,
    @ColumnInfo(name = "refreshed_at_millis") val refreshedAtMillis: Long,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
```

```kotlin
// articles — core/database/.../articles/ArticleDao.kt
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

    /** Page 1 of a refresh: the cache becomes exactly [articles]. */
    @Transaction
    suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        deleteAll()
        upsert(articles)
        upsertPageState(state)
    }

    /** A further page: [articles] go after the cached ones (an article the server moved between pages is updated in place). */
    @Transaction
    suspend fun appendPage(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
        upsert(articles)
        upsertPageState(state)
    }

    @Query("DELETE FROM articles")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(articles: List<ArticleEntity>)

    @Upsert
    suspend fun upsertPageState(state: ArticlePageStateEntity)
}
```

- **[Project]** Entities and DAOs are **public** (the feature's data module reads them) and live in `core.database.<feature>`.
- **[Project]** Table and column names are `snake_case` (`tableName`, `@ColumnInfo`). They are a storage format: renaming one is a migration.
- **[Kotlin]** Entities store primitives: epoch millis (`Long`), not `Instant`; enums as `String`. Keep an explicit `position` column when the server's order matters.
- **[KMP]** Reads for the UI return `Flow`. One-shot reads and writes are `suspend`. **Every DAO function is `suspend` or returns `Flow`**: blocking DAO functions don't compile for iOS.
- **[Kotlin]** Writes with several steps are `@Transaction` DAO functions. Use `@Upsert` for server data that can arrive twice.
- **[KMP]** No `LiveData`, `Cursor`, `SupportSQLiteDatabase`, `SupportSQLiteQuery` or `allowMainThreadQueries()` (none exists with the bundled driver on iOS). Use the `SQLiteConnection` / `SQLiteDriver` APIs.

### The database and its builders

**[Project]** There is **one** `AppDatabase` (`core:database`) by default. Another database needs a reason named in its KDoc: a different lifecycle (wiped on logout, one per account), a large cache that's safe to throw away, or different security needs such as encryption. The size of the entity list and feature ownership are not reasons, because feature packages inside `AppDatabase` already separate the files ([ADR 0026](../../../docs/adr/0026-one-database-by-default.md)). Every database is opened by `DatabaseFactory.create<T>(fileName)` (Android: the private database directory; iOS: Documents), bound once as a `@Single` in `CoreDatabaseModule` (`fun appDatabase(factory: DatabaseFactory): AppDatabase = factory.create(DatabaseFiles.APP_DATABASE)`). The factory finishes the builder with the generic `buildDatabase(dispatchers)` (bundled SQLite driver, queries on `dispatchers.io`), and tests finish theirs the same way (**kmp-integration-testing**). Never call `Dispatchers.IO` or build a database in a feature (Konsist: `BugRulesTest.roomDatabases_areBuiltOnlyByTheDatabaseFactory`). `AppDatabaseConstructor` has no hand-written `actual`s: Room's KSP processor generates them. Full detail: [references/room-database.md](references/room-database.md).

### Adding an entity (or a table to an existing feature)

**[Project]** Generate it: `scripts/new-table.sh <feature> <Model> (--rows <ends> [--keep-days <n>] | --parent <Model>) [--table <name>] [--database <Name>Database]` does steps 1 to 4 and 6 (an entity with `id`, `title` and `updated_at_millis` to replace, a DAO with `observeAll` / `upsert` and the cleanup for `--rows` or `--parent` ([How rows go away](#how-rows-go-away)), its DAO integration test, and from the second table on a migration test). On the empty shell the first table takes `PlaceholderEntity`'s place and the version stays 1, since nothing has shipped. Every later table needs the previous version's JSON committed: the script stops without it. Run it after `remove-samples.sh`; next to the samples, the table joins their lists in `AppDatabase`, which `remove-samples.sh` resets. `--database` puts the table in another database (default `AppDatabase`). When that database doesn't exist yet, the table creates it at version 1 and `--reason "<why>"` is required ([ADR 0026](../../../docs/adr/0026-one-database-by-default.md)): the script writes the `@Database` class with the reason in its KDoc, its file name in `DatabaseFiles`, and its `@Single` binding in `CoreDatabaseModule`. Every later table in it migrates it like any other. By hand, the steps are:

1. Entity and DAO in `core/database/src/commonMain/…/core/database/<feature>/`.
2. Add the entity to `@Database(entities = …)` and an `abstract fun <noun>Dao()` to `AppDatabase`.
3. Bump `version`, add `AutoMigration(from = n, to = n + 1)` (or a manual `Migration`), and append the version to the KDoc log (`vN: …`).
4. Add `@Single fun <noun>Dao(database: AppDatabase)` to `CoreDatabaseModule`, and `get<<Noun>Dao>()` to `KoinGraphContractTest`.
5. Build once so the new schema JSON is exported to `core/database/schemas/<database FQN>/<version>.json` (one folder per database), and commit it. Migration tests build the old version from these files (`createExportedSchema<AppDatabase>(version = n)`, or the other database's class), so no SQL is copied by hand.
6. Tests: a DAO integration test and a migration test (**kmp-integration-testing** [DAO + in-memory Room](../kmp-integration-testing/SKILL.md#dao--in-memory-room), [Migration tests](../kmp-integration-testing/SKILL.md#migration-tests)).

- **[Project] Migrations:** prefer `autoMigrations` (add an `AutoMigrationSpec` when Room asks, for renames and deletions). Write a manual `Migration` only when the auto-migration can't express the change: override `migrate(connection: SQLiteConnection)` (not the `SupportSQLiteDatabase` overload) and run each statement with `connection.execSQL(...)`.
- **[Project]** Never edit an exported schema or reuse a version number; every schema change needs a migration and its test.

### How rows go away

**[Project]** Every entity says how its rows go away with `@RowsLiveUntil` (`core:database`). `TableRowsTest` (`:architecture-test`, part of `check`) fails when an entity doesn't say it, when no DAO does it, and when **no code calls that DAO function**. A table without an answer only grows, and nobody notices on a new phone.

```kotlin
// core/database — articles/ArticleEntity.kt (live code, abridged)
@RowsLiveUntil(RowEnd.REPLACED, RowEnd.TOO_OLD)
@Entity(tableName = "articles")
```

| `RowEnd` | For | What the check wants |
| --- | --- | --- |
| `REPLACED` | a cached list, a table of one row | one `@Transaction` function that gets the new rows, deletes the old ones and writes (`replaceAll`), so nothing is deleted before the load succeeded; or `@PrimaryKey val id: Int = SINGLE_ROW_ID` |
| `TOO_OLD` | a log, an item that no list replaces | a called `DELETE … WHERE <time> < :millis`. The owner of the data chooses the limit, as a named constant |
| `SENT` | what the server needs first | a second answer that says when a sent row may go. With `TOO_OLD` the age counts from the sending (`sent_at_millis`, null until then), so a row that isn't sent never expires |
| `REMOVED_BY_USER` | what the user made and expects to find again | a `DELETE` called from outside the DAO, and nothing that replaces or expires the rows |

| Table | Ends | Why |
| --- | --- | --- |
| `articles` | `REPLACED`, `TOO_OLD` | the list is the server's latest answer; an article opened on its own isn't in it and goes after a week |
| `article_page_state`, `timer_run` | `REPLACED` | one row |
| `publisher` | `REPLACED` | the server sends the whole list |
| `task_event` | `TOO_OLD` | a log: its daily cleanup task keeps a week |
| `pending_writes` | `SENT` | the outbox, a **queue**: a row is a copy to send, and goes when the server has it. Named as one in `TableRowsTest`, with the reason |

- **[Project] Sending deletes nothing.** Keep a sent order or payment as long as the product needs it. Only a queue of copies empties itself, and a new one needs its line in `TableRowsTest.QUEUES`.
- **[Project] Rows of a child table** (the lines of an order) go with their parent: `ForeignKey(…, onDelete = ForeignKey.CASCADE)`, an index on its column, and the same answer as the parent. Write a parent before its children and change it with `@Upsert`: a delete and insert takes the children along, and so does a `replaceAll` of the parent's table.
- **[Project] Look for the row that no query reaches.** An article opened from a deep link isn't in the list, so replacing the list never deleted it: `ArticleEntity` needs both answers.
- **[Project] Clean up where you write.** A table can only grow when something is written. A periodic task passes the check too (the background work sample shows one), but iOS may not run it for weeks.
- **[Project] The check reads code, it doesn't run it.** Whether the limit fits, and whether a caller is itself ever called, it can't know. The DAO's integration test shows that the right rows go.
- **[Project] Removing the user's data** empties every table, whatever it says here ([ADR 0042](../../../docs/adr/0042-remove-user-data.md)).
- **[Project] No general expiry for tables** (ADR 0044): every query would need the filter. A draft that is over after a while goes into a [temporary store](#temporary-stores).

### Encrypted columns

**[Project]** The database file isn't encrypted ([ADR 0030](../../../docs/adr/0030-encrypted-storage.md)): no maintained driver does it on both platforms. A `TEXT` column with personal data is encrypted by the local data source with `EncryptedColumn` (`core:database`). The entity holds the encrypted text and the DAO doesn't change:

```kotlin
// core/database — sync/RoomPendingWriteStore.kt (live code, abridged)
    private val payloads = EncryptedColumn("pending_writes.payload", cipher)

    ): EmptyResult<DataError.Local> = payloads.encrypt(payload).flatMap { encrypted ->
        safeDbCall { dao.insert(PendingWriteEntity(kind = kind, payload = encrypted, requestKey = requestKey)) }
    }
```

- Such a column can't be used in `WHERE`, `ORDER BY`, an index or a join. Keep ids, dates and states plain.
- Reading gives `NOT_FOUND` when the key is lost (a restore onto another device): delete the row, or show it without that value. Any other failure is about now: keep the row.
- **Encrypting an existing column needs no schema change.** Old rows are read as they are and encrypted when next written. When they must not stay plain, rewrite them all once from a one-time background task.
- **Several private values of one row** are one column too: `EncryptedValue` (`core:database`) encrypts a `@Serializable` class as a whole, so encryption is set up once per table and a property added later is encrypted without further code:

```kotlin
// Illustrative: notes are private; the date stays plain, because the list is sorted by it
@Entity(tableName = "notes")
data class NoteEntity(@PrimaryKey val id: Long, val content: String, @ColumnInfo(name = "edited_at_millis") val editedAtMillis: Long)

@Serializable
internal data class NoteContent(val title: String, val text: String)

@Factory
internal class NoteLocalDataSourceImpl(private val dao: NoteDao, cipher: DataCipher) : NoteLocalDataSource {
    private val contents = EncryptedValue("notes.content", NoteContent.serializer(), cipher)

    override suspend fun save(note: Note): EmptyResult<DataError.Local> = contents.encrypt(note.toContent()).flatMap { encrypted ->
        safeDbCall { dao.upsert(NoteEntity(note.id, encrypted, note.editedAt.toEpochMilliseconds())) }
    }
}
```

  - `decrypt` gives null for a value that is lost for good (its key is gone, or it no longer fits the class): treat the row as never stored. The loss is reported once. A failure is about now: keep the row.
  - A property added after a release needs a default value; then older rows are still read, without a database migration.
  - Each emission of an observed list decrypts every row, so page or filter long lists in the query. Data that is public (a news cache) gains nothing from encryption.

---

## Local data source

```kotlin
// articles — local/ArticleLocalDataSource.kt + ArticleLocalDataSourceImpl.kt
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

- **[Project]** Every `suspend` call goes through `safeDbCall` (`core:database`: `SQLITE_FULL` → `DISK_FULL`, anything else → `UNKNOWN`, `CancellationException` rethrown).
- **[Project]** `Flow` reads are passed through as they are: an observe stream doesn't return `Result` (**kmp-clean-architecture** [Repositories: observe vs command](../kmp-clean-architecture/SKILL.md#repositories-observe-vs-command)).
- **[Project]** It speaks entities; mapping to the domain happens in the repository.
- **[Project]** `@Factory`: the state is in the database, not in the class.

---

## What survives when the user leaves

**[Project]** Decide where a value goes by what the user expects when they come back, not by "the app was closed". Leaving, pausing and ending are three things: Home, a phone call and locking the phone only send the app to the background, where the system may stop its code and end the process later, unseen.

| What happened | In memory: ViewModel, `@Single` | `SavedStateHandle`, `rememberSaveable`, back stack | `createTemporary` | Persistent store, Room |
| --- | --- | --- | --- | --- |
| In the background, process alive | yes | yes | yes | yes |
| The system ended the process | no | **Android: yes. iOS: no** | yes | yes |
| Swiped away | the ViewModel no; a `@Single` can live on (Android) | no | yes | yes |
| Force stop, crash in use, restart of the phone | no | don't count on it | yes | yes |

A temporary value also ends at its limits, and "Delete my data" or uninstalling removes everything.

| Losing it when the user comes back after a phone call would be | Keep it in |
| --- | --- |
| fine: a filter, an open tab | the ViewModel |
| annoying, but quick to type again: one short text | the ViewModel with `saveInHandle` (**kmp-presentation-mvi** [Process death](../kmp-presentation-mvi/SKILL.md#process-death)); iOS can still lose it |
| a real loss: a long form, a flow of several screens | a [temporary store](#temporary-stores) |
| wrong at any time: settings, saved work | a persistent store or Room |
| a risk if it stayed: a one-time code, a password | memory only |

- **Guaranteed:** what was in memory is gone with the process, and an `update` that returned `Success` is on the disk.
- **Documented by Android:** saved state comes back after the system ended the process, as it was when the app left the screen. Not after the user swiped the app away or force-stopped it.
- **Never guaranteed:** that the process survives in the background, that timers run there, or that the app hears of its end. So **save at every change, never "on close"** (live: `ReportDetailsViewModel`).

---

## DataStore (typed, `core:datastore`)

**[Project]** Use DataStore only for **small, structured settings and metadata**: theme mode, onboarding done, a sync cursor that isn't tied to Room rows. Lists of records go to Room. Secrets go to `SecureStore` ([Token storage](#token-storage)).

**[KMP]** This project uses **typed DataStore** (`DataStore<T>` with a kotlinx.serialization JSON serializer, artifact `datastore-core-okio`), not Preferences DataStore. One `@Serializable` class per file gives defaults, atomic `copy` updates and compile-checked fields instead of loose string keys. Protobuf isn't used, because protobuf-javalite doesn't run on iOS. Decision: [ADR 0004](../../../docs/adr/0004-network-config-and-storage-patterns.md).

`core:datastore` provides (live code; full listing and a complete store in [references/datastore-store.md](references/datastore-store.md)):

| API | What it does |
| --- | --- |
| `KeyValueStore<T>` | one file: `val data: Flow<T>` (its first value is the file's, never a placeholder), `suspend fun current(): T` and `suspend fun update(transform): EmptyResult<DataError.Local>` |
| `PreloadedKeyValueStore<T>` | a `KeyValueStore<T>` that is also a `Preload` (`core:common`), read before the first frame, with `val value: StateFlow<T>` ([Preloaded stores](#preloaded-stores)) |
| `TemporaryKeyValueStore<T>` | a `KeyValueStore<T>` whose value is over after a while, with `suspend fun clear()` ([Temporary stores](#temporary-stores)) |
| `KeyValueStoreFactory.createPersistent(fileName, serializer)` / `createPreloaded(…)` / `createTemporary(…)` | bound to `DataStoreKeyValueStoreFactory` in `core:datastore`: builds the store in `AppDirectories` on `dispatchers.io`; `createPreloaded` reads the file at once in the app scope; a corrupt file resets to the default |
| `JsonDataStoreSerializer<T>(defaultValue, serializer)` | JSON with `ignoreUnknownKeys` + `encodeDefaults`; an unreadable file throws `CorruptionException` |
| `DataStoreFiles.EXTENSION` | `".json"` |
| `safeDataStoreCall { }` | the error boundary: `IOException` → `DataError.Local` (`KeyValueStore.update` already uses it) |

A new store is a data class with defaults, its serializer object, a file-name constant and **one store class**.

**[Project]** Generate it: `scripts/new-store.sh <feature> <Name> [--preload | --temporary]` writes, in `feature/<feature>/data/local/`:
- `<Name>Preferences` with one field to replace, `<Name>Serializer`, and `<Name>Files` naming `"<feature>_<name>.json"` (it stops if another store uses that file);
- `<Name>Store` (`@Single`; with `--preload` a `PreloadedKeyValueStore` bound with `@Single(binds = [Preload::class])`, with `--temporary` a `TemporaryKeyValueStore` with its two limits);
- `<Name>StoreTest` on the host (the file's format round trip, the store on `FakeKeyValueStore`) and `<Name>StoreIntegrationTest` on a real file (device and simulator);
- the data module's serialization and device test plugins and its `core:datastore` / `core:testing` dependencies, when they are missing.

Then give the stored class your fields and inject the store into the repository that owns the concern. The scaffold check (`scripts/ci-scaffold.sh`) generates one store of each kind.


```kotlin
// feature/registration/data — local/ProfileStore.kt (live code, abridged: imports and KDoc)
@Single
internal class ProfileStore(factory: KeyValueStoreFactory) :
    KeyValueStore<ProfilePreferences> by factory.createPersistent(ProfileFiles.PROFILE, ProfilePreferencesSerializer, encrypted = true)
```

```kotlin
// feature/settings/data — repository/SettingsRepositoryImpl.kt (live code, abridged)
internal class SettingsRepositoryImpl(private val store: AppSettingsStore) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = store.data.map { it.toDomain() }.distinctUntilChanged()

    private suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<SettingsError> =
        store.update { stored -> transform(stored.toDomain()).toPreferences() }.mapError { SettingsError.Data(it) }
}
```

- **[Project]** The repository injects the store class (`<Noun>Store`) and maps to the domain itself; the store is the data source (it is the error boundary). The class only delegates to `factory.createPersistent(…)` (or `createPreloaded`, `createTemporary`): no `<Noun>StoreImpl` and no extra methods, unless the feature needs more than read-all / update-all over one file. A unit test builds it on a fake: `AppSettingsStore(FakeKeyValueStore(…).asFactory())`.
- **[Project] One file per concern**, named `"<feature>_<name>.json"` from a constant (live: `SettingsFiles.APP_SETTINGS = "settings_app" + DataStoreFiles.EXTENSION`), created **exactly once** by its `@Single` store class: a second store on the same file throws on its first read, until the first one's scope is cancelled. Each DataStore's scope is a child of the app scope, so a device test that starts the graph again cancels the `ApplicationScope` first (live: `KoinGraphTest.tearDown`). The factory rejects a name without the extension or with a `/`.
- **[Project] Each store is its own class**, never a function returning `KeyValueStore<…>`. Koin keys a binding by its class without type arguments, so two `KeyValueStore<…>` bindings are one key: the second silently replaces the first, and the first's reader crashes with a `ClassCastException` (this crashed the app on launch once the registration sample added a second store, KMP-2909). A class is its own key, needs no `@Named` string (Konsist refuses one in main code), and can stay `internal`. Konsist `KoinBindingsTest` fails on a binding function with a generic return type and on a `KeyValueStore<…>` or `PreloadedKeyValueStore<…>` constructor parameter. The class is common code: no `androidMain` / `iosMain`, no path.
- **[Project]** Where files live is decided once, by the app: `AppDirectories` (`core:common`), bound in `:composeApp` per platform (`files`: Android `filesDir`, iOS Documents). Its `cache` is only for what can be loaded again, such as images: the system may empty it. The iOS `AppDatabase` uses the same directory.
- **[Project]** The stored class (`<Noun>Preferences`) is `internal` and separate from the domain model, just like DTOs and entities. Enums are stored as `String` and mapped with a safe fallback, so an unknown value can't corrupt the file.
- **[Kotlin]** Adding a field with a default is safe (`ignoreUnknownKeys`, `encodeDefaults`). `@SerialName` values are a storage format: renaming or reinterpreting one needs a `DataMigration`. `KeyValueStoreFactory.createPersistent` takes no migrations yet: the first store that needs one adds `migrations: List<DataMigration<T>> = emptyList()` to it (`createDataStore` already passes them on), with an integration test.
- **[Kotlin] Read a store without guessing.** `data` is a `Flow` whose first value is the file's, so an observer never sees a placeholder; a command reads the value with `current()`, which waits for the first read. There is no synchronous read of a store that isn't preloaded: a `StateFlow` that started at the default answered "no saved profile" right after launch (the registration bug, `ProfileRepositoryIntegrationTest`, KMP-4201). Only a preloaded store has `value`, for a synchronous read after the launch gate.
- **[Project]** `safeDataStoreCall` follows the same contract as `safeDbCall` (**kmp-error-handling** [The boundary contract](../kmp-error-handling/SKILL.md#the-boundary-contract)): `okio.IOException` becomes `DataError.Local` (`DISK_FULL` for a full disk, otherwise `UNKNOWN`), and a bug in the update lambda crashes. A corrupt file never reaches it: the serializer turns it into a `CorruptionException`, and the handler resets the file to defaults.


### Encrypted stores

**[Project]** A file with personal data (an email address, a birthday, an address) is created with `encrypted = true` (ADR 0030, live: `ProfileStore`). Nothing else changes for the store or its readers.

- `EncryptedFile` writes `ENC1` and the output of `DataCipher` (`core:common/security`, AES-256-GCM, bound by `core:security`). The file name is authenticated: one store's file can't stand in for another's.
- A store that wasn't encrypted before just gets the parameter: its plain file is still read, and encrypted when the store is first opened (`EncryptPlainFile`).
- When the key is lost (a restore onto another device), the store starts from its default and the loss is reported. When the key can't be read *right now* (an iPhone not unlocked since its restart), reads give the default, updates fail, and the file is kept.
- Don't encrypt everything: a preloaded store waits for the key before the first frame, and a theme isn't a secret. Tokens go to `SecureStore`, not here.
- Tests use `FakeDataCipher` (`core:testing`): `failure` for a key that can't be read, a second fake with another `key` for a lost one.

### Temporary stores

**[Project]** A draft that several screens edit, and that must survive when the system ends the app, goes into a temporary store (ADR 0044, live: `ReportDraftStore`; [what survives when](#what-survives-when-the-user-leaves); which screen keeps what: **kmp-navigation** [A flow of several screens](../kmp-navigation/SKILL.md#a-flow-of-several-screens)). Everything else is persistent (`createPersistent`), or isn't stored at all.

```kotlin
// feature/reports/data — local/ReportDraftStore.kt (live code, abridged: imports and KDoc)
@Single
internal class ReportDraftStore(factory: KeyValueStoreFactory) :
    TemporaryKeyValueStore<ReportDraftPreferences> by factory.createTemporary(
        ReportFiles.DRAFT,
        ReportDraftSerializer,
        expiresAfter = EXPIRES_AFTER,
        atMost = AT_MOST,
        encrypted = true, // the user may write anything into it
    ) {
    private companion object {
        /** Since the last change: long enough to go on tomorrow morning. */
        val EXPIRES_AFTER = 1.days

        /** Since the first step, however often it is changed. */
        val AT_MOST = 7.days
    }
}
```

- **[Project] Both limits are decided per flow,** as named constants next to the store. A code the user typed or a payment: minutes. A long form: days. Whichever limit comes first ends the value; reading it extends neither.
- **[Project] No caller looks at the time.** Once the value is over, `data` and `current()` give the default, `update` starts from it, and who observes `data` gets the default at that moment.
- **[Project] Call `clear()`** when the flow is completed, and when the user confirms "Discard changes?". The limits are for the user who never comes back.
- **[Project] Read the store again before the last step** (`current()` right before the order is sent): what a screen shows may be older than the limits allow.
- **[Project]** Personal data in a draft is encrypted like in any other store (`encrypted = true`).
- The file lies in a folder of its own that no backup takes along, and starts with its times in plain text. What is over is deleted at the start of the app (`TemporaryFiles.deleteExpired()`, called by `initKoin`), also when a later version no longer has the store.
- **Tests:** `clear()` on `FakeKeyValueStore` is how a value ends in a unit test; an integration test moves the `TestClock` it gives the factory.

### Preloaded stores

**[Project]** A value the **first frame** shows (the theme, wallpaper colors, a stored flag that adds a button or an icon) must never start at its default and then jump. Make its store a `PreloadedKeyValueStore`, built with `createPreloaded`. The store is then a `Preload` too, and the app holds its first frame until every preloaded file is read (ADR 0023):

```kotlin
// feature/settings/data — local/AppSettingsStore.kt (live code, abridged: imports and KDoc)
@Single(binds = [Preload::class])
internal class AppSettingsStore(factory: KeyValueStoreFactory) :
    PreloadedKeyValueStore<AppSettingsPreferences> by factory.createPreloaded(SettingsFiles.APP_SETTINGS, AppSettingsSerializer)
```

- **[Project] Nothing else changes.** The repository, the use cases and the ViewModels read the store as before, with no null, no `isLoaded` flag and no wait of their own. `LaunchGate` (`:composeApp`) collects every `Preload`; `AppShell` draws nothing and creates no ViewModel until all are done, and Android keeps its splash screen (it leaves when the first screen has something to draw, which `StatefulContent` takes care of: **kmp-presentation-mvi**, Offline-first lists). A ViewModel then starts its collection in `init` on `Dispatchers.Main.immediate`, and a store-backed flow delivers the stored value synchronously, so its first state is the stored one.
- **[Project] Decide per file, not per key.** A DataStore file is read whole. Put the values the first frame shows in a small preloaded file, and everything else (any number of settings) in files that aren't preloaded. Those are read when first used: an observer waits for the file, and a command's `current()` too. The splash screen waits for the slowest preload, at most `LaunchGate.LIMIT` (1 s, then the app opens anyway and logs the late ones by name).
- **[Project] Each preload is its own class**, like the store, bound with `binds = [Preload::class]`: Koin binds a class to the interfaces it names, and the store names `PreloadedKeyValueStore`, not `Preload` (Konsist `aPreloadedStore_isBoundAsAPreload`). `getAll<Preload>()` then collects every one, unnamed. Functions returning `Preload` would all be one key and replace each other (Konsist `KoinBindingsTest.aCollectedType_isBoundByClassesAlone`: `LaunchGate` takes a `List<Preload>`).
- **[Kotlin] Keep flows built on a preloaded store plain:** `map`, `combine`, `distinctUntilChanged`, no `flowOn` and no `stateIn` into another scope. A copy shared in another scope catches up a moment later, which brings the flash back (live: `AppearanceSource.appearance` is a `Flow`, not a `StateFlow`).
- **[Project]** Other startup reads can be a `Preload` too (`Preload(name) { … }`, `core:common`), for example a flag in `SecureStore`: declare it as a class of its own (`class FlagPreload(…) : Preload by Preload("flag") { … }`). Never block the main thread to get a value early instead.
- **[Project] Tests:** a unit test uses `FakeKeyValueStore`, which has its value at once and serves every kind of store (seed and inspect it through `value`). The app UI tests run the real stores on files in a fresh `testAppDirectories()` (`core:testing`) and set their content with `setShellContent`, which waits for the shell to draw (**kmp-ui-testing** [E2E](../kmp-ui-testing/SKILL.md#e2e)).

---

## Repository (offline-first)

```kotlin
// articles — repository/ArticleRepositoryImpl.kt (KDoc and imports removed)
@Single // owns the pager and its lock: one instance
internal class ArticleRepositoryImpl(
    remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    clock: Clock,
) : ArticleRepository {
    private val pager = Pager.offlineFirst(
        remote = ArticleRemotePageSource(remote, PAGE_SIZE),
        local = ArticleLocalPageStore(local),
        firstKey = 0,
        cacheTtl = CACHE_TTL,
        clock = clock,
    ).map { it.toDomain() }.mapError(::toArticlesError)
    private val article = OfflineFirstItem(
        remote = ArticleRemoteItemSource(remote),
        local = ArticleLocalItemStore(local),
        cacheTtl = CACHE_TTL,
        clock = clock,
    )

    override fun pagedArticles(): Pager<Article, ArticlesError> = pager

    override fun observeArticle(id: Long): Flow<Article?> = local.observeArticle(id).map { it?.toDomain() }

    override suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError> = article.refreshIfStale(id).mapError { error ->
        if (error == DataError.Network.NOT_FOUND) ArticlesError.NotFound else toArticlesError(error)
    }

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)

    private companion object {
        const val PAGE_SIZE = 20
        val CACHE_TTL = 15.minutes
    }
}
```

- **[Project]** `@Single internal`; Koin binds it to `ArticleRepository` automatically (**kmp-di-koin**). Constructor parameters are interfaces only: data sources, stores and the injected `kotlin.time.Clock` (never `Clock.System`; Konsist's `CodingRulesTest` fails `./gradlew check`).
- **[Project] Room is the single source of truth.** The repository writes network results into Room, and the ViewModel only observes the Room `Flow` through a use case. It never observes a network response, so offline, refresh and a second screen all show the same data.
- **[Project]** Observe functions return `Flow<Domain>` and never fail. Commands (`refresh`, login, submit) are `suspend` functions returning `Result` / `EmptyResult<<Feature>Error>`, **not** a `Flow` that emits once.
- **[Project]** Caching policy (TTL, refresh-if-stale) lives here, with its constants in a `companion object`. Decide freshness with `isFresh(refreshedAt, ttl, clock)` from `core:common` (`cache/CachePolicy.kt`) and the injected `Clock`: never refreshed and a future timestamp (the clock went backwards) are both stale. Don't write the comparison again in a repository.
- **[Kotlin]** A `Mutex` runs commands that write the same rows one at a time, so a load-more can't append to a list a refresh is replacing. A paged list gets this from its `Pager` (below); a repository with other commands writing shared rows holds its own `Mutex`.
- **[Project]** A command that two callers may start at once (a refresh from two screens, a double pull) goes through `SingleFlight` (the pager's `refresh` already does), so they share one request (`kotlin-coroutines` [Single-flight](../kotlin-coroutines/SKILL.md#single-flight-one-call-for-concurrent-callers)). A `Mutex` alone would send the request twice, one after the other.
- **[Project]** Errors are wrapped once, at the end of the chain (`mapError`), into the feature's error type.
- **[Project]** Backend error codes the feature reacts to are promoted to `<Feature>Error` cases here, so presentation never compares strings. With an envelope backend:

```kotlin
// Illustrative
private fun toCommentsError(error: DataError): CommentsError =
    if (error is DataError.Api && error.code == ApiCodes.SUBSCRIPTION_REQUIRED) CommentsError.SubscriptionRequired
    else CommentsError.Data(error)

private object ApiCodes { const val SUBSCRIPTION_REQUIRED = "SUBSCRIPTION_REQUIRED" }
```

### Paging

**[Project]** Every paged list is a `Pager<Item, E>` (`core:common`, `paging/`, [ADR 0033](../../../docs/adr/0033-one-pager.md)). The repository decides where its pages are kept; the use case, the ViewModel (`bindPager`, **kmp-presentation-mvi** [Paged lists](../kmp-presentation-mvi/SKILL.md#paged-lists)) and the screen are the same for both:

| | `Pager.offlineFirst(remote, local, firstKey, cacheTtl, clock)` | `Pager.online(firstKey, itemKey) { key -> … }` |
| --- | --- | --- |
| Choose it when | the list should open offline or at once (a feed, orders) | old rows are useless or must not be stored (live prices, results of a filter) |
| Pages are kept | in Room, through the feature's `LocalPageStore` | in memory, until the screen closes |
| Opened offline | the stored list | the error screen with Retry |
| Coming back to the screen | refreshes when older than `cacheTtl` | keeps the loaded pages; only a pull replaces them |
| The repository | `@Single`, holds one pager for every caller | makes a new one per call: `fun pagedPrices(): Pager<…> = Pager.online(…)` |

```kotlin
// articles — repository/ArticleRepositoryImpl.kt (live code): an online list is all of this, with no table, store or cache time
    override fun onlineArticles(): Pager<Article, ArticlesError> = Pager.online(firstKey = 0, itemKey = Article::id) { offset ->
        fetchPage(offset)
    }.mapError(::toArticlesError)
```

An offline-first pager needs neither Room nor Ktor; a feature gives it two small adapters and keeps its own DAO, resource and error type:

```kotlin
// core/common — paging/PagingSources.kt (live code, abridged: KDoc)
data class Page<Key : Any, Item>(
    val items: List<Item>,
    val nextKey: Key?,
)

data class PageState<Key : Any>(
    val nextKey: Key?,
    val refreshedAt: Instant,
)

fun interface RemotePageSource<Key : Any, Item> {
    suspend fun fetch(key: Key): Result<Page<Key, Item>, DataError.Remote>
}

interface LocalPageStore<Key : Any, Item> {
    fun observeItems(): Flow<List<Item>>

    fun observePageState(): Flow<PageState<Key>?>

    /** Null before the first successful refresh. */
    suspend fun pageState(): Result<PageState<Key>?, DataError.Local>

    suspend fun replaceAll(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local>

    suspend fun append(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local>
}
```

```kotlin
// articles — remote/ArticleRemotePageSource.kt (live code, abridged: imports)
/** Offset paging: the key is the position of the page's first article. */
internal class ArticleRemotePageSource(
    private val remote: ArticleRemoteDataSource,
    private val pageSize: Int,
) : RemotePageSource<Int, ArticleEntity> {
    override suspend fun fetch(key: Int): Result<Page<Int, ArticleEntity>, DataError.Remote> =
        remote.fetchPage(offset = key, limit = pageSize).map { page -> Page(items = page.toEntities(key), nextKey = page.nextOffset(key)) }
}
```

1. **The key type is the API's paging strategy:** `Int` offset (articles), `Int` page number, or `String` cursor. The `RemotePageSource` works out the next key from the response (the mapper, as `nextOffset` below), so the pager never does arithmetic on keys. `Item` is what the store keeps: the entity offline-first, the domain model online.
2. `Pager.map`, `filter` and `mapError` turn it into domain models and the feature's error, once, in the repository. A use case may filter further (live: `GetArticlesUseCase`).
3. **Offline-first:** items and a **single-row page-state table** (next key, last refresh time) live in Room. The `LocalPageStore` writes the key **in the same `@Transaction`** as the items (`replaceAll` / `append`); it maps `PageState` to the feature's state entity (`ArticleLocalPageStore`).
4. `refresh()` fetches the first page and **replaces** the pages. `loadNextPage()` fetches from the last key and **appends**; with nothing loaded yet it loads the first page, and at the end it makes no call. `refreshIfStale()` uses `isFresh` with the `cacheTtl`.
5. Paging ends on the last page, **on an empty page and on a next key equal to the key just loaded**, so a misbehaving server can't make paging loop. The pager checks both; the mapper still returns null for an empty page.
6. An item the server moved to a later page (offset paging, when something new was published) is listed once. Offline-first: a `position` (offset + index) and `@Upsert` update it in place. Online: `itemKey`.
7. Refresh and load-more run one at a time (a `Mutex` inside the pager); concurrent refreshes share one request (`SingleFlight`).

- **[Project]** Tests: the pagers are covered once (`core/common/src/commonTest/.../paging/PagerTest.kt` for the shared rules, `OnlinePagerTest.kt` for the in-memory store). A feature tests its repository with fake data sources (`ArticleRepositoryImplTest`), which runs its two adapters as well; it doesn't repeat the pager's ordering tests.
- **[Project]** AndroidX Paging 3 isn't used: ADR 0033 has the reasons and when to look again.

### Offline-first single item

**[Project]** A detail screen's item is offline-first too, through `OfflineFirstItem<Key, Item>` in `core:common` (`cache/`), the pager's counterpart: it asks the server only when the item isn't stored, or was stored `cacheTtl` ago or longer, so a deep link to an item that was never listed (one past the first page) works. Like the pager, it needs neither Room nor Ktor:

```kotlin
// core/common — cache/OfflineFirstItem.kt (live code, abridged: KDoc)
fun interface RemoteItemSource<Key : Any, Item> {
    suspend fun fetch(key: Key): Result<Item, DataError.Remote>
}

interface LocalItemStore<Key : Any, Item> {
    suspend fun storedAt(key: Key): Result<Instant?, DataError.Local>

    suspend fun save(item: Item, storedAt: Instant): EmptyResult<DataError.Local>
}
```

1. **Each stored item has a stored-at time** (`ArticleEntity.storedAtMillis`). An item from a page is as fresh as the list: the `LocalPageStore` stamps it with the page state's `refreshedAt`, so opening a listed item makes no call until the list is old.
2. **An item fetched on its own isn't listed.** It goes in the same table with no `position`; the list query reads only rows with one (`WHERE position IS NOT NULL`), a refresh of the list deletes only those, and saving one that is listed keeps its place (`ArticleDao.upsertOne`, one `@Transaction`).
3. `refreshIfStale(key)` asks the server for a missing, old or future-stamped item (`isFresh`); `refresh(key)` always does. Concurrent refreshes of one key share one request (`SingleFlight`). A failure stores nothing, so a cached copy stays.
4. The repository exposes `observe<Item>(id)` from its DAO and one command, `refresh<Item>IfStale(id)`, and promotes the source's not-found (`DataError.Network.NOT_FOUND` for HTTP 404) to the feature's error (`ArticlesError.NotFound`), so the screen can say the item doesn't exist instead of "try again". The ViewModel's side: **kmp-presentation-mvi** [Offline-first items](../kmp-presentation-mvi/SKILL.md#offline-first-items).

- **[Project]** Tests: `OfflineFirstItem` is covered once (`core/common/src/commonTest/.../cache/OfflineFirstItemTest.kt`); the repository test runs the feature's two adapters with fake data sources (`ArticleRepositoryImplTest`), and the DAO's integration test checks the unlisted rows (`ArticleDaoIntegrationTest`).

### Offline-first list without paging

**[Project]** A list the server sends in one response (categories, countries, publishers) needs no pager: it is saved and gets old as one, so it is one `OfflineFirstItem` with the key `Unit`. The local data source is its `LocalItemStore`:

```kotlin
// publishers — repository/PublisherRepositoryImpl.kt (live code, abridged)
private val publishers = OfflineFirstItem<Unit, List<Publisher>>(
    remote = { remote.fetchPublishers().map { it.toDomain() } },
    local = local,
    cacheTtl = CACHE_TTL,
    clock = clock,
)
```

- **Replace the rows in one `@Transaction`** (`PublisherDao.replaceAll`), so a row the server dropped goes away and the UI never sees half a list. `storedAt` is the oldest row's time; an empty list has none, so it is asked for again each time.
- **Live sample:** `feature/publishers`, from the menu of the articles list. Its screen is the one `scripts/new-feature.sh` generates, plus a refresh of an old list when it is visible again (`ScreenStarted`).
- The repository has `observe<Items>()`, `refreshIfStale()` (opening the screen) and `refresh()` (the pull); the use case picks one with `onlyIfStale`.

### Search

**[Project]** A server search isn't offline-first: its results are an answer to one query, not data to keep, so they aren't stored and don't touch the cached list. The repository has one stateless command that returns a `Page` of domain models, keyed like the list's pages:

```kotlin
// articles — repository/ArticleRepositoryImpl.kt (live code)
override suspend fun searchArticles(query: String, offset: Int): Result<Page<Int, Article>, ArticlesError> = fetchPage(offset, query).mapError(::toArticlesError)

/** One page that isn't stored: the online list's and the search's. */
private suspend fun fetchPage(offset: Int, query: String? = null): Result<Page<Int, Article>, DataError.Remote> =
    remote.fetchPage(offset = offset, limit = PAGE_SIZE, search = query)
        .map { page -> Page(items = page.results.map { it.toDomain() }, nextKey = page.nextOffset(offset)) }
```

- The query is one more parameter of the list's resource (`Articles(search = …)`, left out when null), so the list and the search share the remote call and its paging rule (`nextOffset`).
- A result maps to the domain through the entity (`ArticleDto.toDomain()`), so it reads exactly like a cached article; opening one that isn't cached loads it ([Offline-first single item](#offline-first-single-item)).
- The ViewModel's side (debounce, cancellation, paging the results): **kmp-presentation-mvi** [Search](../kmp-presentation-mvi/SKILL.md#search).


### Offline writes

**[Project]** A save that must reach the server even when the device is offline goes through the outbox ([ADR 0027](../../../docs/adr/0027-offline-writes-outbox.md)): `Outbox` in `core:common` (`sync/`), its queue in `AppDatabase` (the `pending_writes` table, bound to `PendingWriteStore`), and a one-time task of the feature that sends it. It needs no new module: the feature already depends on `core:background`.

```kotlin
// registration — repository/ProfileRepositoryImpl.kt (live code)
override suspend fun save(profile: Profile): Result<Profile, RegistrationError> {
    val requestKey = newRequestKey()
    return when (val sent = service.create(profile.username, profile.email, registered = store.sentUsername(), requestKey = requestKey)) {
        is Result.Success -> keep(profile.copy(status = ProfileStatus.Sent))
        is Result.Failure -> if (sent.error.isTransient) queue(profile, requestKey) else Result.Failure(toRegistrationError(sent.error))
    }
}
```

1. **Send first, queue on a transient failure only.** Online, the save behaves as before, and the server's refusal still lands on the form. Only a failure a retry can fix (`DataError.isTransient`: no connection, a timeout, 429, a 5xx) queues the write.
2. **One request key per write, kept across retries.** The write is queued with the key of the attempt that failed, so if that request did reach the server, the queued one is answered without a second save. The server (or the stand-in) answers a repeated key with its first answer; a real API takes it in an `Idempotency-Key` header.
3. **The feature keeps its own status**, never the queue: registration keeps its profile as `Pending`, and the sender moves it to `Sent`, or to `Rejected` when the server refuses it later (`PendingWriteSender.onRejected`). The screen observes it.
4. **The send is a feature task.** Its `TaskDefinition` has a long `RetryPolicy`, and its handler is `Outbox(kind, store).sendPending(sender).toTaskOutcome()`. Each queued save schedules it with `TaskConstraints.Connected` and `ExistingTaskPolicy.Replace` (a running send may have read the queue before the new write). Writes of one `kind` go oldest first; a transient failure stops the run and keeps the order.
5. **The payload** is the feature's `@Serializable` write (`ProfileWrite`). It is stored: it only gains fields with defaults, and `kind` is never renamed after release.

- **[Project]** Tests: `OutboxTest` covers the queue once. A feature's repository test uses `FakePendingWriteStore` and `FakeBackgroundScheduler` from `core:testing` and runs its handler directly: offline save, sent once when back online, still offline, a lost answer not saved twice, a later refusal (`ProfileRepositoryImplTest`). The table has `RoomPendingWriteStoreIntegrationTest`.

---

## Mappers

```kotlin
// articles — mapper/ArticleMappers.kt (abridged)
internal fun ArticleDto.toEntity(position: Int?) = ArticleEntity(
    id = id,
    title = title.trim(),
    imageUrl = imageUrl?.takeIf { it.isNotBlank() },
    publishedAtMillis = publishedAt?.toEpochMilliseconds(),
    position = position,
    // …
)

/** The page as entities, numbered from the page's [offset]. */
internal fun ArticlePageResponse.toEntities(offset: Int) = results.mapIndexed { index, dto -> dto.toEntity(offset + index) }

/** Where the page after the one at [offset] starts; null on the last page (or an empty one, so paging can't loop). */
internal fun ArticlePageResponse.nextOffset(offset: Int): Int? = if (next == null || results.isEmpty()) null else offset + results.size
```

- **[Project]** `internal` top-level `to<Target>()` extensions in `mapper/<Noun>Mappers.kt`. Pure: no I/O, no `Clock`, no DI (pass values such as `position` or a timestamp in).
- **[Project] Directions:** `Response/Dto.toEntity()` when writing server data, `Entity.toDomain()` when reading, `Params.toRequest()` when sending, `Preferences.toDomain()` / `Domain.toPreferences()` for stores. Data the user creates on the device (a draft, a local note) is written with `<Domain>.toEntity()`. A domain model is never stored or sent as-is, so a Room column or a JSON field can change without touching the domain.
- **[Kotlin]** Mappers are where server data gets cleaned: trim text, blank → `null`, unparsable dates (an unreadable date sorts as the epoch) and unknown enum values → a documented fallback. Nothing throws on bad server data.
- **[Project]** Mapping happens in the data layer only. UI models are mapped in presentation (**kmp-presentation-mvi**).

---

## Token storage

**[KMP]** Tokens live in **`SecureStore`** (`core:security`): Keychain generic-password items with `AfterFirstUnlockThisDeviceOnly` on iOS; AES-256-GCM with an Android Keystore key over a private SharedPreferences file on Android (not the deprecated `EncryptedSharedPreferences`). iOS keeps Keychain items when the user deletes the app, so `initKoin` calls `forgetEarlierInstall` first: at the first launch after a reinstall (the files folder is empty) it removes them, after an update never. A new Keychain service name goes into `KeychainConfig.services`.

```kotlin
// core/security — SecureStore.kt (live code, abridged: KDoc)
interface SecureStore {
    /** The stored value, or `Success(null)` when there is none. `Failure(NOT_FOUND)` means stored values were lost (key invalidated). */
    suspend fun get(key: String): Result<String?, DataError.Local>
    suspend fun put(key: String, value: String): EmptyResult<DataError.Local>
    suspend fun remove(key: String): EmptyResult<DataError.Local>
    /** Removes every value of this app. Signing out calls `UserData.removeAll()`, which includes this. */
    suspend fun clear(): EmptyResult<DataError.Local>
}
```

- **[Project]** A lost Keystore key clears the store and returns `Failure(NOT_FOUND)`, so the caller signs the user out instead of crashing.
- **[Project]** The Ktor `Auth` plugin reads tokens through `TokenProvider` (`core:network`: `current()`, single-flight `refresh()`, `null` = signed out). This project binds `SignedOutTokenProvider` in `:composeApp` (no `Authorization` header). An auth feature implements `TokenProvider` on top of `SecureStore` in its data module and deletes `SignedOutTokenProvider`. Optional token capture from the envelope: **kmp-network** [Token rotation](../kmp-network/SKILL.md#token-rotation-through-the-envelope-optional).
- **[Project]** Key names are constants in the auth data module. Tokens never go in DataStore, Room, logs or build config.

---

## Removing a user's data

**[Project]** Signing out, or "delete my data", is one injected call: `UserData.removeAll()` (`core:common`, [ADR 0042](../../../docs/adr/0042-remove-user-data.md)). It cancels the background tasks, empties every `UserDataStore` and schedules the periodic tasks again; the app keeps running and its screens follow. Navigate to a start screen after it: a ViewModel still holds what it had.

- A feature's preferences (`KeyValueStoreFactory`) and tables (`AppDatabase`) are covered without code of its own, and so is a downloaded file (`FileDownloads`).
- New storage (a file, a second database, an SDK that keeps something) gets a `@Single internal class … : UserDataStore` next to it. `UserDataTest` (`:architecture-test`) fails until it is named there. A library that writes on its own is found on the device: `KoinGraphContractTest` fails for every file left after `removeAll()` that isn't in its `staysOnTheDevice`.
- Tests use `FakeUserData` (`core:testing`).

## Wiring a data module

```kotlin
// articles — feature/articles/data/build.gradle.kts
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
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
        }
    }
}
```

```kotlin
// articles — di/ArticlesDataModule.kt
@Module
@ComponentScan("<base package>.feature.articles.data")
@Configuration
class ArticlesDataModule
```

- **[Project]** Add `projects.core.datastore` / `projects.core.security` only when the module uses them. Allowed dependencies of `feature:x:data`: its own domain, shared `domain:*` / `data:*`, `core:common`, `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability`. Never presentation modules, UI cores, Compose or another feature (`checkModuleDependencies` fails `./gradlew check`; **kmp-module-structure**).
- **[Project]** Annotations: data sources `@Factory`; repositories `@Single` when they hold state; a `KeyValueStore` file as its own `@Single` store class; anything else that needs construction logic as a `@Single` provider function in the module class.
- **[Project]** Add the module to `:composeApp` (`implementation`) and `coverage/build.gradle.kts`, and make `KoinGraphContractTest` resolve what each new provider function provides (**kmp-di-koin**).

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `KtorRemoteDataSource`, `RoomLocalDataSource`, `OfflineFirstNewsRepository` | `<Noun>RemoteDataSourceImpl`, `<Noun>LocalDataSourceImpl`, `<Noun>RepositoryImpl` ([Data source vs repository](#data-source-vs-repository)) |
| A command returning `Flow<Result<…>>` that emits once | `suspend fun …(): Result` / `EmptyResult` ([Repository (offline-first)](#repository-offline-first)) |
| `Result.Error`, `runCatching` in a repository | `Result.Failure` from the data source boundary (**kmp-error-handling**) |
| `withContext(Dispatchers.IO)` | Nothing: Room and DataStore run on the injected `AppDispatchers.io` |
| `Clock.System.now()` | The injected `kotlin.time.Clock` |
| Preferences DataStore with string keys | A typed JSON store ([DataStore](#datastore-typed-coredatastore)) |
| Proto DataStore | A JSON serializer (protobuf-javalite doesn't run on iOS) |
| `EncryptedSharedPreferences` | `SecureStore` ([Token storage](#token-storage)) |
| `Migration.migrate(SupportSQLiteDatabase)`, `allowMainThreadQueries()`, `LiveData` | `migrate(SQLiteConnection)`, `suspend` / `Flow` DAO functions |
| A feature database module | Entities and DAOs in `core:database/<feature>/` |
| Paging 3 `RemoteMediator` | A page-state table ([Paging](#paging)) |
| `@Insert(onConflict = REPLACE)` for server data | `@Upsert` |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Remote data source | `<Noun>RemoteDataSource` / `<Noun>RemoteDataSourceImpl` | `ArticleRemoteDataSourceImpl` |
| Local data source | `<Noun>LocalDataSource` / `<Noun>LocalDataSourceImpl` | `ArticleLocalDataSourceImpl` |
| DataStore store | class `<Noun>Store : KeyValueStore<<Noun>Preferences>`, stored class `<Noun>Preferences`, serializer `<Noun>Serializer`; `PreloadedKeyValueStore` when the first frame shows it | `AppSettingsStore`, `AppSettingsPreferences` |
| Repository | `<Noun>Repository` (domain) / `<Noun>RepositoryImpl` (data) | `ArticleRepositoryImpl` |
| Request / response / nested | `<Action>Request` / `<Name>Response` / `<Name>Dto` | `LoginRequest` (illustrative), `ArticlePageResponse` |
| Entity / DAO | `<Noun>Entity` / `<Noun>Dao`; page state `<Noun>PageStateEntity` | `ArticleEntity`, `ArticlePageStateEntity` |
| Table / column | `snake_case` | `article_page_state`, `published_at_millis` |
| Request URL | `<ApiResource>` resource class | `Articles` |
| DataStore file | `"<feature>_<name>.json"` constant | `SettingsFiles.APP_SETTINGS` |
| Mapper | `to<Target>()` extension | `toEntity()`, `toDomain()`, `toRequest()` |
| Platform providers | `di/Platform<Name>DataBindings.{android,ios}.kt` | `PlatformSettingsDataBindings.android.kt` (illustrative) |
| DI module | `<Name>DataModule` | `ArticlesDataModule` |

---

## Checklist: a feature's data layer

- [ ] The domain interface, models and `<Feature>Error` exist first (**kmp-clean-architecture**, **kmp-error-handling**).
- [ ] Request/response/DTO classes are `internal @Serializable` with `@SerialName` everywhere and defaults for optional fields; mappers have no `?: ""` / `?: emptyList()` fallbacks ([Network models](#network-models)).
- [ ] Entities and DAO are in `core:database/<feature>/`, registered in `AppDatabase` (version bump + migration + KDoc log), the DAO provided in `CoreDatabaseModule`, the schema JSON exported and committed ([Adding an entity](#adding-an-entity-or-a-table-to-an-existing-feature)).
- [ ] Every DAO function is `suspend` or returns `Flow`; multi-step writes are `@Transaction` ([Entities and DAOs](#entities-and-daos)).
- [ ] Every data source and repository is an interface plus `…Impl`; no class is named after a library ([Data source vs repository](#data-source-vs-repository)).
- [ ] Remote impls call `safeApiCall` / `safeRawApiCall`; local impls call `safeDbCall` / `safeDataStoreCall`; repositories contain no `try`/`catch`.
- [ ] The repository is `@Single internal`, uses only interfaces + the injected `Clock`, exposes Room `Flow`s for reads and `Result` for commands, and maps errors to `<Feature>Error` ([Repository (offline-first)](#repository-offline-first)).
- [ ] Mappers are pure, `internal`, and tolerate bad server data ([Mappers](#mappers)).
- [ ] Each DataStore file: a file-name constant and one `@Single internal class <Noun>Store` in common code (a `PreloadedKeyValueStore` if the first frame shows it), from `scripts/new-store.sh <feature> <Name> [--preload | --temporary]` or copied from `feature:settings:data` ([DataStore](#datastore-typed-coredatastore)), and test the store on a real file (`SettingsRepositoryIntegrationTest`).
- [ ] No hardcoded paths, query names, error codes, qualifiers or TTLs outside constants.
- [ ] Gradle deps match the allowed matrix; the module is in `:composeApp` and `coverage`; `./gradlew :androidApp:assembleDevDebug` passes ([Wiring a data module](#wiring-a-data-module)).
- [ ] Tests: mappers and repository with fakes (**kmp-unit-testing**); remote impls with `TestServer` + `testHttpClient`, DAO and migrations with in-memory Room, stores with a temp file (**kmp-integration-testing**).
