package com.yandey.kmplate.core.presentation.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.error_no_internet
import com.yandey.kmplate.core.presentation.generated.resources.error_server
import com.yandey.kmplate.core.presentation.generated.resources.error_unknown
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class DataErrorMapperTest {
    @Test
    fun aBackendMessage_isNeverShownByDefault() {
        val error = DataError.Api(
            code = "INVALID_CREDENTIALS",
            message = "SQL error at line 3",
            fieldErrors = listOf(DataError.Api.FieldError("password", "SQL error at line 3")),
        )

        error.toMessage() shouldBe UiText.Resource(Res.string.error_unknown)
    }

    @Test
    fun networkErrors_mapToTheirSharedMessage() {
        DataError.Network.NO_INTERNET.toMessage() shouldBe UiText.Resource(Res.string.error_no_internet)
        DataError.Network.SERVICE_UNAVAILABLE.toMessage() shouldBe UiText.Resource(Res.string.error_server)
    }

    @Test
    fun everyDataError_mapsToAResourceMessage_neverDynamicText() {
        val all: List<DataError> = DataError.Network.entries + DataError.Local.entries + DataError.Api(code = "ANY")

        all.forEach { error -> withClue("error=$error") { error.toMessage()::class shouldBe UiText.Resource::class } }
    }
}