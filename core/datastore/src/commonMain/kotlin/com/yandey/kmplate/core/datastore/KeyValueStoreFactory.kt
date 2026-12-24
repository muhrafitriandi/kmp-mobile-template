package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.common.security.DataCipher
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import okio.IOException
import okio.Path.Companion.toPath
import org.koin.core.annotation.Single

/**
 * Builds every [KeyValueStore] in the app's files directory, so a feature's store is common code only: no platform
 * source sets, no path. Each file is its own annotated class that calls [create] or [createPreloaded] once (`@Single
 * internal class ProfileStore(factory: KeyValueStoreFactory) : KeyValueStore<ProfilePreferences> by factory.create(…)`):
 * a second store on the same file throws on its first read. A unit test of such a class hands it a fake with
 * `FakeKeyValueStore.asFactory()` (`core:testing`).
 *
 * `encrypted = true` encrypts the file on the device (ADR 0030), for personal data that a copy of the phone's storage must
 * not show. A file from before is encrypted when the store is first opened. When the key is lost (a restore onto another
 * device) the store starts from its default, so keep only what can be loaded or typed in again. Never for tokens: `SecureStore`.
 */
interface KeyValueStoreFactory {
    /** A store read when it is first collected or asked for. [fileName] follows `<feature>_<name>.json`. */
    fun <T> create(
        fileName: String,
        serializer: JsonDataStoreSerializer<T>,
        encrypted: Boolean = false,
    ): KeyValueStore<T>

    /** A store read at once, in the app scope, that holds the first frame until it is read (ADR 0023). Its [Preload] name is [fileName]. */
    fun <T> createPreloaded(
        fileName: String,
        serializer: JsonDataStoreSerializer<T>,
        encrypted: Boolean = false,
    ): PreloadedKeyValueStore<T>
}

/** The app's [KeyValueStoreFactory]: DataStore files in [AppDirectories], read and written in the [ApplicationScope]. */
@Single
class DataStoreKeyValueStoreFactory(
    private val directories: AppDirectories,
    private val dispatchers: AppDispatchers,
    private val appScope: ApplicationScope,
    private val cipher: DataCipher,
) : KeyValueStoreFactory {
    override fun <T> create(
        fileName: String,
        serializer: JsonDataStoreSerializer<T>,
        encrypted: Boolean,
    ): KeyValueStore<T> = DataStoreKeyValueStore(dataStore(fileName, serializer, encrypted), serializer.defaultValue)

    override fun <T> createPreloaded(
        fileName: String,
        serializer: JsonDataStoreSerializer<T>,
        encrypted: Boolean,
    ): PreloadedKeyValueStore<T> = PreloadedDataStoreKeyValueStore(dataStore(fileName, serializer, encrypted), serializer.defaultValue, appScope, name = fileName)

    private fun <T> dataStore(
        fileName: String,
        serializer: JsonDataStoreSerializer<T>,
        encrypted: Boolean,
    ): DataStore<T> {
        require(fileName.endsWith(DataStoreFiles.EXTENSION)) { "A store file ends with ${DataStoreFiles.EXTENSION}: [$fileName]" }
        val path = directories.file(fileName)
        val parent = appScope.coroutineContext[Job]
        if (!encrypted) return createDataStore(serializer, dispatchers, parent) { path }
        val file = EncryptedFile(fileName, cipher)
        return createDataStore(EncryptedSerializer(serializer, file), dispatchers, parent, listOf(EncryptPlainFile(file, path.toPath()))) { path }
    }
}

/**
 * The file as DataStore reads it: the first value of [data] is the file's, after one read on the IO dispatcher. A read
 * that fails with an I/O error gives the default, like a missing file, instead of failing every collector, and is reported; a corrupt
 * file was already reset to it by [createDataStore].
 */
internal open class DataStoreKeyValueStore<T>(
    private val dataStore: DataStore<T>,
    private val defaultValue: T,
) : KeyValueStore<T> {
    override val data: Flow<T> = dataStore.data.catch {
        if (it !is IOException) throw it
        UnexpectedFailures.report(it)
        emit(defaultValue)
    }

    override suspend fun current(): T = data.first()

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> = safeDataStoreCall { dataStore.updateData { transform(it) } }.asEmptyResult()
}

/**
 * Read once, eagerly, in [scope]; [value] then follows every write, so reads are synchronous after the launch gate.
 * [await] returns only after [value] holds the read value. A read that fails still releases it: the launch must not wait
 * for a broken file. [data] waits for that read and then follows [value], so a collector after the gate gets the stored
 * value at once, with no dispatch (the theme on the first frame).
 */
internal class PreloadedDataStoreKeyValueStore<T>(
    dataStore: DataStore<T>,
    defaultValue: T,
    scope: CoroutineScope,
    override val name: String,
) : DataStoreKeyValueStore<T>(dataStore, defaultValue),
    PreloadedKeyValueStore<T> {
    private val state = MutableStateFlow(defaultValue)
    private val firstRead = CompletableDeferred<Unit>()

    override val value: StateFlow<T> = state.asStateFlow()

    override val data: Flow<T> = flow {
        firstRead.await()
        emitAll(state)
    }

    init {
        scope.launch {
            super.data.collect {
                state.value = it
                firstRead.complete(Unit)
            }
        }.invokeOnCompletion { firstRead.complete(Unit) }
    }

    override suspend fun await() = firstRead.await()
}