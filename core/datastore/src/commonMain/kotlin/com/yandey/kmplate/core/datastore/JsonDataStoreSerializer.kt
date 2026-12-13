package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

/** Unknown keys are ignored and defaults are written, so adding a field never breaks an existing file. */
internal val DataStoreJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Typed DataStore with a kotlinx.serialization JSON file (kmp-data-layer skill, "DataStore" section). A file that can't be read throws
 * [CorruptionException], which [createDataStore]'s handler turns into a reset to [defaultValue].
 */
public abstract class JsonDataStoreSerializer<T>(
    /** The value of a missing or unreadable file. */
    override val defaultValue: T,
    private val serializer: KSerializer<T>,
) : OkioSerializer<T> {
    /** Decodes the file. A file that isn't valid JSON for [T] throws [CorruptionException]. */
    override suspend fun readFrom(source: BufferedSource): T = try {
        DataStoreJson.decodeFromString(serializer, source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    } catch (e: IllegalArgumentException) {
        // A JSON value of the wrong type (a string where an object belongs) arrives as IllegalArgumentException.
        throw CorruptionException(CORRUPT_FILE_MESSAGE + serializer.descriptor.serialName, e)
    }

    /** Encodes [t] as JSON into [sink]. */
    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(DataStoreJson.encodeToString(serializer, t))
    }

    private companion object {
        const val CORRUPT_FILE_MESSAGE = "Cannot read "
    }
}