package com.yandey.kmplate.feature.settings.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the settings feature: only saving to the device can fail. */
sealed interface SettingsError : Error {
    data class Data(val error: DataError) : SettingsError
}