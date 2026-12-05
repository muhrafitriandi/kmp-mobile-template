package com.yandey.kmplate.feature.settings.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import kotlinx.coroutines.flow.StateFlow

/** The `settings_app.json` file. Reads are synchronous after startup; an unreadable file reads as the defaults. */
internal interface AppSettingsStore {
    val settings: StateFlow<AppSettings>

    suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<DataError.Local>
}