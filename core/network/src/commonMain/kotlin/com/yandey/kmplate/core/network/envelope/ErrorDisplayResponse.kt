package com.yandey.kmplate.core.network.envelope

import com.yandey.kmplate.core.common.result.ErrorNotice
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `display` block of an error: a sheet the backend fills in. Every field is optional.
 *
 * @property title What happened.
 * @property description Why, and what the user can do.
 * @property imageUrl An `https` picture; anything else is ignored.
 * @property primary The main button.
 * @property secondary The other button.
 */
@Serializable
data class ErrorDisplayResponse(
    @SerialName("title") val title: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("primary") val primary: ErrorButtonResponse? = null,
    @SerialName("secondary") val secondary: ErrorButtonResponse? = null,
)

/**
 * A button of [ErrorDisplayResponse].
 *
 * @property label Its text.
 * @property action `retry`, `dismiss`, `open_url` or `deep_link`. Anything else closes the sheet, so an old app version survives a new action.
 * @property target The URL of `open_url`, or the link of `deep_link`.
 */
@Serializable
data class ErrorButtonResponse(
    @SerialName("label") val label: String? = null,
    @SerialName("action") val action: String? = null,
    @SerialName("target") val target: String? = null,
)

/** Null when there is nothing to read in it: a sheet with only buttons says nothing, so the app's own message is better. */
internal fun ErrorDisplayResponse.toNotice(): ErrorNotice? {
    val title = title.orNullIfBlank()
    val description = description.orNullIfBlank()
    if (title == null && description == null) return null
    return ErrorNotice(
        title = title,
        description = description,
        imageUrl = imageUrl?.takeIf { it.startsWith(HTTPS, ignoreCase = true) },
        primary = primary?.toButton(),
        secondary = secondary?.toButton(),
    )
}

private fun ErrorButtonResponse.toButton() = ErrorNotice.Button(label = label.orNullIfBlank(), action = toAction())

private fun ErrorButtonResponse.toAction(): ErrorNotice.Action {
    val target = target.orNullIfBlank()
    return when {
        action == RETRY -> ErrorNotice.Action.Retry
        action == OPEN_URL && target != null -> ErrorNotice.Action.OpenUrl(target)
        action == DEEP_LINK && target != null -> ErrorNotice.Action.OpenLink(target)
        else -> ErrorNotice.Action.Dismiss
    }
}

private fun String?.orNullIfBlank(): String? = this?.takeIf(String::isNotBlank)

private const val HTTPS = "https://"
private const val RETRY = "retry"
private const val OPEN_URL = "open_url"
private const val DEEP_LINK = "deep_link"