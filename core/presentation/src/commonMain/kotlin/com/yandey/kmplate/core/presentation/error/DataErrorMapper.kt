package com.yandey.kmplate.core.presentation.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.error_disk_full
import com.yandey.kmplate.core.presentation.generated.resources.error_forbidden
import com.yandey.kmplate.core.presentation.generated.resources.error_no_internet
import com.yandey.kmplate.core.presentation.generated.resources.error_not_found
import com.yandey.kmplate.core.presentation.generated.resources.error_payload_too_large
import com.yandey.kmplate.core.presentation.generated.resources.error_server
import com.yandey.kmplate.core.presentation.generated.resources.error_timeout
import com.yandey.kmplate.core.presentation.generated.resources.error_too_many_requests
import com.yandey.kmplate.core.presentation.generated.resources.error_unauthorized
import com.yandey.kmplate.core.presentation.generated.resources.error_unknown
import com.yandey.kmplate.core.presentation.generated.resources.error_update_required
import com.yandey.kmplate.core.presentation.text.UiText
import org.jetbrains.compose.resources.StringResource

/**
 * Shared message for every technical error. Feature mappers delegate `<Feature>Error.Data` here (kmp-error-handling).
 * A backend message ([DataError.Api.message]) is never shown by default: only a feature mapper may opt in with `UiText.Dynamic`.
 */
fun DataError.toMessage(): UiText = UiText.Resource(
    when (this) {
        is DataError.Api -> Res.string.error_unknown
        is DataError.Local -> messageRes()
        is DataError.Network -> messageRes()
    },
)

private fun DataError.Local.messageRes(): StringResource = when (this) {
    DataError.Local.DISK_FULL -> Res.string.error_disk_full
    DataError.Local.NOT_FOUND -> Res.string.error_not_found
    DataError.Local.UNKNOWN -> Res.string.error_unknown
}

private fun DataError.Network.messageRes(): StringResource = when (this) {
    DataError.Network.NO_INTERNET -> Res.string.error_no_internet

    DataError.Network.REQUEST_TIMEOUT -> Res.string.error_timeout

    DataError.Network.SERVER_ERROR, DataError.Network.SERVICE_UNAVAILABLE -> Res.string.error_server

    DataError.Network.UNAUTHORIZED -> Res.string.error_unauthorized

    DataError.Network.FORBIDDEN -> Res.string.error_forbidden

    DataError.Network.NOT_FOUND -> Res.string.error_not_found

    DataError.Network.TOO_MANY_REQUESTS -> Res.string.error_too_many_requests

    DataError.Network.PAYLOAD_TOO_LARGE -> Res.string.error_payload_too_large

    DataError.Network.UPDATE_REQUIRED -> Res.string.error_update_required

    // The user can't act on these; the details go to logs, not to the screen.
    DataError.Network.BAD_REQUEST, DataError.Network.CONFLICT, DataError.Network.SERIALIZATION, DataError.Network.UNKNOWN -> Res.string.error_unknown
}