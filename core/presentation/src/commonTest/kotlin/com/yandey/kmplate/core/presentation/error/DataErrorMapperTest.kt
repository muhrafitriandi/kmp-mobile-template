package com.yandey.kmplate.core.presentation.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.error_no_internet
import com.yandey.kmplate.core.presentation.generated.resources.error_server
import com.yandey.kmplate.core.presentation.generated.resources.error_unknown
import com.yandey.kmplate.core.presentation.text.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class DataErrorMapperTest {
    @Test
    fun aBackendMessage_isNeverShownByDefault() {
        val error = DataError.Api(code = "INVALID_CREDENTIALS", message = "SQL error at line 3", field = "password")

        assertEquals(UiText.Resource(Res.string.error_unknown), error.toMessage())
    }

    @Test
    fun networkErrors_mapToTheirSharedMessage() {
        assertEquals(UiText.Resource(Res.string.error_no_internet), DataError.Network.NO_INTERNET.toMessage())
        assertEquals(UiText.Resource(Res.string.error_server), DataError.Network.SERVICE_UNAVAILABLE.toMessage())
    }

    @Test
    fun everyDataError_mapsToAResourceMessage_neverDynamicText() {
        val all: List<DataError> = DataError.Network.entries + DataError.Local.entries + DataError.Api(code = "ANY")

        all.forEach { error -> assertEquals(UiText.Resource::class, error.toMessage()::class, "error=$error") }
    }
}