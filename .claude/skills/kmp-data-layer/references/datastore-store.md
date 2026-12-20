# DataStore: the API and a store, end to end

Reference for **kmp-data-layer** [DataStore](../SKILL.md#datastore-typed-coredatastore). The binding rules are in the skill; this file holds the full `core:datastore` API and a complete store to copy.

## What `core:datastore` provides

```kotlin
// core/datastore — commonMain (live code, abridged: KDoc and imports removed)
internal val DataStoreJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

abstract class JsonDataStoreSerializer<T>(
    override val defaultValue: T,
    private val serializer: KSerializer<T>,
) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T = try {
        DataStoreJson.decodeFromString(serializer, source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    } catch (e: IllegalArgumentException) {
        // A JSON value of the wrong type (a string where an object belongs) arrives as IllegalArgumentException.
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(DataStoreJson.encodeToString(serializer, t))
    }

    private companion object {
        const val CORRUPT_FILE_MESSAGE = "Cannot read "
    }
}

interface KeyValueStore<T> {
    val data: StateFlow<T>

    suspend fun awaitFirstRead()

    suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local>
}

fun KeyValueStore<*>.preload(name: String): Preload = Preload(name) { awaitFirstRead() }

interface KeyValueStoreFactory {
    /** [fileName] follows `<feature>_<name>.json`. */
    fun <T> create(fileName: String, serializer: JsonDataStoreSerializer<T>): KeyValueStore<T>
}

@Single
class DataStoreKeyValueStoreFactory(
    private val directories: AppDirectories,
    private val dispatchers: AppDispatchers,
    private val appScope: ApplicationScope,
) : KeyValueStoreFactory {
    override fun <T> create(fileName: String, serializer: JsonDataStoreSerializer<T>): KeyValueStore<T> {
        require(fileName.endsWith(DataStoreFiles.EXTENSION)) { "A store file ends with ${DataStoreFiles.EXTENSION}: [$fileName]" }
        val path = directories.file(fileName)
        return DataStoreKeyValueStore(createDataStore(serializer, dispatchers, parent = appScope.coroutineContext[Job]) { path }, serializer.defaultValue, appScope)
    }
}

internal class DataStoreKeyValueStore<T>(
    private val dataStore: DataStore<T>,
    defaultValue: T,
    scope: CoroutineScope,
) : KeyValueStore<T> {
    private val state = MutableStateFlow(defaultValue)
    private val firstRead = CompletableDeferred<Unit>()

    override val data: StateFlow<T> = state.asStateFlow()

    init {
        scope.launch {
            dataStore.data.collect {
                state.value = it
                firstRead.complete(Unit)
            }
        }.invokeOnCompletion { firstRead.complete(Unit) }
    }

    override suspend fun awaitFirstRead() = firstRead.await()

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> = safeDataStoreCall { dataStore.updateData { transform(it) } }.asEmptyResult()
}

internal fun <T> createDataStore(
    serializer: JsonDataStoreSerializer<T>,
    dispatchers: AppDispatchers,
    parent: Job? = null,
    producePath: () -> String,
): DataStore<T> = DataStoreFactory.create(
    storage = OkioStorage(fileSystem = systemFileSystem, serializer = serializer, producePath = { producePath().toPath() }),
    corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
    scope = CoroutineScope(dispatchers.io + SupervisorJob(parent)),
)

internal expect val systemFileSystem: FileSystem

object DataStoreFiles {
    const val EXTENSION: String = ".json"
}

suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    // …
}
```

- `systemFileSystem` is `FileSystem.SYSTEM` in both androidMain and iosMain.
- `safeDataStoreCall` turns an `IOException` into `DISK_FULL` or `UNKNOWN` (full code in **kmp-error-handling** [The boundary contract](../../kmp-error-handling/SKILL.md#the-boundary-contract)).
- The directory is `AppDirectories`, bound by `:composeApp`: `filesDir` on Android, not the cache directory, which the system may delete; the Documents directory on iOS, which survives updates.
- `core:datastore` binds only the factory (`DataStoreKeyValueStoreFactory`, auto-bound to `KeyValueStoreFactory`); each feature declares its own store classes on it. The factory is an interface so a unit test can hand a store class a fake: `FakeKeyValueStore(…).asFactory()`.

## A store, end to end

The live store is `settings`' `AppSettingsStore` (a `KeyValueStore<AppSettingsPreferences>`) (theme and dynamic color). The listing below is its shape, abridged; `onboardingDone` is illustrative. Everything is in `commonMain`.

```kotlin
// local/AppSettingsPreferences.kt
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

// local/AppSettingsStore.kt: the store is its own class, so it is its own Koin key
@Single
internal class AppSettingsStore(factory: KeyValueStoreFactory) : KeyValueStore<AppSettingsPreferences> by factory.create(SettingsFiles.APP_SETTINGS, AppSettingsSerializer)

// mapper/: enums stored as String, read with a safe fallback
internal fun AppSettingsPreferences.toDomain() = AppSettings(
    themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM,
    onboardingDone = onboardingDone,
)
internal fun AppSettings.toPreferences() = AppSettingsPreferences(themeMode = themeMode.name, onboardingDone = onboardingDone)

// repository/SettingsRepositoryImpl.kt: maps to the domain and DataError.Local to SettingsError
@Factory
internal class SettingsRepositoryImpl(private val store: AppSettingsStore) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = store.data.map { it.toDomain() }.distinctUntilChanged()

    private suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<SettingsError> =
        store.update { stored -> transform(stored.toDomain()).toPreferences() }.mapError { SettingsError.Data(it) }
}
```

The live domain enum is `ThemePreference` (the snippet's `ThemeMode` stands for it): the design system's `ThemeMode` is a UI type, mapped in presentation (`toThemeMode()`).

## Testing a store

- **Unit:** `FakeKeyValueStore(initial)` from `core:testing` (`datastore/`): an in-memory `data` and a `failure` switch, handed to the store class with `asFactory()` (live: `SettingsRepositoryImplTest`: `AppSettingsStore(store.asFactory())`).
- **Integration** (device and simulator, `*IntegrationTest`): the real `DataStoreKeyValueStoreFactory` with `AppDirectories` on a fresh temp directory and `backgroundScope` as the app scope (live: `SettingsRepositoryIntegrationTest`; the store itself: `KeyValueStoreIntegrationTest` in `core:datastore`).
