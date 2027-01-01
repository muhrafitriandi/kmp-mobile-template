package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.datastore.DataStoreFiles
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The user's language, where the system doesn't keep it (before Android 13). [LanguagePreload] holds the first screen for it. */
internal class LanguageStore(factory: KeyValueStoreFactory) : KeyValueStore<LanguagePreferences> by factory.createPersistent(FILE, LanguageSerializer) {
    companion object {
        const val FILE = "platform_language" + DataStoreFiles.EXTENSION
    }
}

/** @property code The chosen language's code, or null while the app follows the phone. */
@Serializable
internal data class LanguagePreferences(@SerialName("code") val code: String? = null)

private object LanguageSerializer : JsonDataStoreSerializer<LanguagePreferences>(LanguagePreferences(), LanguagePreferences.serializer())