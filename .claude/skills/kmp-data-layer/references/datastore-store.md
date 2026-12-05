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

fun <T> createDataStore(
    serializer: JsonDataStoreSerializer<T>,
    dispatchers: AppDispatchers,
    producePath: () -> String,
): DataStore<T> = DataStoreFactory.create(
    storage = OkioStorage(fileSystem = systemFileSystem, serializer = serializer, producePath = { producePath().toPath() }),
    corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
    scope = CoroutineScope(dispatchers.io + SupervisorJob()),
)

internal expect val systemFileSystem: FileSystem

object DataStoreFiles {
    const val EXTENSION = ".json"
}

suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    // …
}

// androidMain — DataStorePath.android.kt (live code)
fun dataStorePath(context: Context, fileName: String): String = context.applicationContext.filesDir.resolve(fileName).absolutePath

// iosMain — DataStorePath.ios.kt (live code, abridged)
@OptIn(ExperimentalForeignApi::class)
fun dataStorePath(fileName: String): String {
    // …
}
```

- `systemFileSystem` is `FileSystem.SYSTEM` in both androidMain and iosMain.
- `safeDataStoreCall` turns an `IOException` into `DISK_FULL` or `UNKNOWN` (full code in **kmp-error-handling** [safeDataStoreCall](../../kmp-error-handling/SKILL.md#safedatastorecall-coredatastore)).
- Android keeps the file in `filesDir`, not the cache directory, which the system may delete. iOS keeps it in the Documents directory, which survives updates.

`core:datastore` has **no Koin module**: each feature creates its own files.

## A store, end to end

The live store is `AppSettingsStoreImpl` in `feature:settings:data` (theme and dynamic color). The listing below is its shape, abridged; `onboardingDone` is illustrative.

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

`KoinQualifiers.APP_SETTINGS_STORE` lives in `core:common` (`di/CoreCommonModule.kt`, next to `APP_SCOPE`); a new store adds its own constant there. The live domain enum is `ThemePreference` (the snippet's `ThemeMode` stands for it): the design system's `ThemeMode` is a UI type, mapped in presentation (`toThemeMode()`). The repository (`SettingsRepositoryImpl`) only maps `DataError.Local` to `SettingsError`.
