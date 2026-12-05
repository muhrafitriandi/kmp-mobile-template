package com.yandey.kmplate.feature.settings.data.local

import com.yandey.kmplate.core.datastore.DataStoreFiles
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The stored shape, separate from the domain model. Enums are stored by name and read with a fallback. */
@Serializable
internal data class AppSettingsPreferences(
    @SerialName("themePreference") val themePreference: String = DEFAULT_THEME,
    @SerialName("dynamicColor") val dynamicColor: Boolean = true,
) {
    companion object {
        const val DEFAULT_THEME = "SYSTEM"
    }
}

internal object AppSettingsSerializer :
    JsonDataStoreSerializer<AppSettingsPreferences>(AppSettingsPreferences(), AppSettingsPreferences.serializer())

internal object SettingsFiles {
    const val APP_SETTINGS = "settings_app" + DataStoreFiles.EXTENSION
}